#!/bin/bash
set -e
BASE=http://localhost:8080

echo "=================================================================="
echo "MAINTENANCE CMMS SMOKE TEST"
echo "=================================================================="

login() {
  curl -s -X POST "$BASE/api/auth/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4
}
extract_id() {
  grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*'
}

echo
echo "--- 1. Login as admin, dispatcher1, tech1 ---"
ADMIN=$(login admin "Admin@123")
DISPATCHER=$(login dispatcher1 "Manager@123")
TECH=$(login tech1 "Member@123")
TECH_ID=$(curl -s "$BASE/api/users" -H "Authorization: Bearer $ADMIN" | grep -o '"id":[0-9]*,"username":"tech1"' | grep -o '^"id":[0-9]*' | grep -o '[0-9]*')
echo "admin token:      ${ADMIN:0:24}..."
echo "dispatcher token: ${DISPATCHER:0:24}..."
echo "tech token:       ${TECH:0:24}..."
echo "tech1 user id: $TECH_ID"

echo
echo "=================================================================="
echo "PART A: usage-based (meter-triggered) preventive maintenance"
echo "=================================================================="

echo
echo "--- 2. Create category, location, asset, meter (threshold-schedule setup) ---"
CAT_ID=$(curl -s -X POST "$BASE/api/asset-categories" -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"name":"Smoke Pumps '"$RANDOM"'","description":"smoke test category"}' | extract_id)
LOC_ID=$(curl -s -X POST "$BASE/api/asset-locations" -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"code":"SMK-LOC-'"$RANDOM"'","name":"Smoke Location"}' | extract_id)
ASSET_JSON=$(curl -s -X POST "$BASE/api/assets" -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d "{\"assetTag\":\"SMK-PUMP-$RANDOM\",\"name\":\"Smoke Test Pump\",\"categoryId\":$CAT_ID,\"locationId\":$LOC_ID,\"criticality\":\"HIGH\"}")
ASSET_ID=$(echo "$ASSET_JSON" | extract_id)
echo "asset id: $ASSET_ID"

METER_JSON=$(curl -s -X POST "$BASE/api/assets/$ASSET_ID/meters" -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"name":"Running Hours","unit":"HOURS","meterType":"CUMULATIVE"}')
METER_ID=$(echo "$METER_JSON" | extract_id)
echo "meter id: $METER_ID"

echo
echo "--- 3. Create a maintenance program + METER-triggered schedule (threshold=500) ---"
PROGRAM_ID=$(curl -s -X POST "$BASE/api/maintenance-programs" -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"name":"Smoke PM Program","description":"every 500 hours"}' | extract_id)
SCHEDULE_JSON=$(curl -s -X POST "$BASE/api/maintenance-schedules" -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d "{\"programId\":$PROGRAM_ID,\"assetId\":$ASSET_ID,\"name\":\"500hr PM\",\"triggerType\":\"METER\",\"meterId\":$METER_ID,\"meterThresholdValue\":500,\"workOrderNotes\":\"Smoke-test auto PM\"}")
SCHEDULE_ID=$(echo "$SCHEDULE_JSON" | extract_id)
echo "schedule id: $SCHEDULE_ID"
echo "$SCHEDULE_JSON"

echo
echo "--- 4. Record TWO near-simultaneous meter readings that both cross the 500 threshold ---"
( curl -s -X POST "$BASE/api/asset-meters/$METER_ID/readings" -H "Authorization: Bearer $TECH" -H "Content-Type: application/json" \
    -d '{"readingValue":500}' > /tmp/reading1.json ) &
( curl -s -X POST "$BASE/api/asset-meters/$METER_ID/readings" -H "Authorization: Bearer $TECH" -H "Content-Type: application/json" \
    -d '{"readingValue":500}' > /tmp/reading2.json ) &
wait
echo "reading 1: $(cat /tmp/reading1.json)"
echo "reading 2: $(cat /tmp/reading2.json)"

echo
echo "--- 5. Verify EXACTLY ONE PM work order was generated for this schedule (not zero, not two) ---"
GENERATED_COUNT=$(curl -s "$BASE/api/work-orders" -H "Authorization: Bearer $ADMIN" | grep -o "\"scheduleId\":$SCHEDULE_ID" | wc -l)
echo "PM work orders generated for schedule $SCHEDULE_ID: $GENERATED_COUNT"
if [ "$GENERATED_COUNT" -eq 1 ]; then
  echo "PASS: exactly one work order created for the threshold crossing"
else
  echo "FAIL: expected exactly 1, got $GENERATED_COUNT"
  exit 1
fi

echo
echo "=================================================================="
echo "PART B: offline mobile sync - idempotency + conflict resolution"
echo "=================================================================="

echo
echo "--- 6. Dispatcher creates and assigns a corrective work order to tech1 ---"
WO_JSON=$(curl -s -X POST "$BASE/api/work-orders" -H "Authorization: Bearer $DISPATCHER" -H "Content-Type: application/json" \
  -d "{\"assetId\":$ASSET_ID,\"type\":\"CORRECTIVE\",\"priority\":\"MEDIUM\",\"assignedTo\":$TECH_ID,\"description\":\"Smoke test WO\"}")
WO_ID=$(echo "$WO_JSON" | extract_id)
echo "$WO_JSON"
WO_BASE_UPDATED_AT=$(echo "$WO_JSON" | grep -o '"updatedAt":"[^"]*"' | cut -d'"' -f4)
echo "work order id: $WO_ID, baseUpdatedAt (technician's offline snapshot): $WO_BASE_UPDATED_AT"

echo
echo "--- 7. Simulate the technician going offline right after fetching that snapshot, then making a"
echo "        LATER offline edit (marks it COMPLETED) - queued locally, not sent yet ---"
CLIENT_CHANGED_AT=$(date -u -d "+5 minutes" +"%Y-%m-%dT%H:%M:%S.000000Z" 2>/dev/null || date -u +"%Y-%m-%dT%H:%M:%S.000000Z")
IDEMP_KEY=$(cat /proc/sys/kernel/random/uuid 2>/dev/null || echo "11111111-2222-3333-4444-$(date +%s%N | tail -c 13)")

echo
echo "--- 8. WHILE the technician is still offline, the dispatcher independently edits the SAME work order server-side ---"
curl -s -X PATCH "$BASE/api/work-orders/$WO_ID" -H "Authorization: Bearer $DISPATCHER" -H "Content-Type: application/json" \
  -d '{"status":"ON_HOLD"}'
echo
SERVER_STATE=$(curl -s "$BASE/api/work-orders/$WO_ID" -H "Authorization: Bearer $ADMIN")
echo "server state after dispatcher edit: $SERVER_STATE"

echo
echo "--- 9. Technician's device regains connectivity and pushes its queued offline change via /api/sync/push"
echo "        (clientChangedAt is deliberately LATER than the dispatcher's edit -> client should win per policy) ---"
SYNC_RESPONSE=$(curl -s -X POST "$BASE/api/sync/push" -H "Authorization: Bearer $TECH" -H "Content-Type: application/json" \
  -d "{\"deviceId\":\"smoke-test-device\",\"changes\":[{\"idempotencyKey\":\"$IDEMP_KEY\",\"clientSeq\":1,\"entityType\":\"WORK_ORDER_STATUS\",\"clientChangedAt\":\"$CLIENT_CHANGED_AT\",\"workOrderId\":$WO_ID,\"newStatus\":\"COMPLETED\",\"completionNotes\":\"Fixed while offline\",\"baseUpdatedAt\":\"$WO_BASE_UPDATED_AT\"}]}")
echo "$SYNC_RESPONSE"

echo
echo "--- 10. Verify the conflict was resolved per policy: client's later edit wins, server's ON_HOLD is logged not lost ---"
if echo "$SYNC_RESPONSE" | grep -q "CONFLICT_CLIENT_WON"; then
  echo "PASS: sync reported CONFLICT_CLIENT_WON as expected (offline edit was later)"
else
  echo "FAIL: expected CONFLICT_CLIENT_WON in sync response"
  exit 1
fi
FINAL_STATE=$(curl -s "$BASE/api/work-orders/$WO_ID" -H "Authorization: Bearer $ADMIN")
echo "final work order state: $FINAL_STATE"
if echo "$FINAL_STATE" | grep -q '"status":"COMPLETED"'; then
  echo "PASS: work order status is COMPLETED (client's later edit survived)"
else
  echo "FAIL: expected status COMPLETED"
  exit 1
fi

echo
echo "--- 11. Idempotency: resubmit the EXACT SAME sync batch (simulating a dropped-connection retry) ---"
RETRY_RESPONSE=$(curl -s -X POST "$BASE/api/sync/push" -H "Authorization: Bearer $TECH" -H "Content-Type: application/json" \
  -d "{\"deviceId\":\"smoke-test-device\",\"changes\":[{\"idempotencyKey\":\"$IDEMP_KEY\",\"clientSeq\":1,\"entityType\":\"WORK_ORDER_STATUS\",\"clientChangedAt\":\"$CLIENT_CHANGED_AT\",\"workOrderId\":$WO_ID,\"newStatus\":\"COMPLETED\",\"completionNotes\":\"Fixed while offline\",\"baseUpdatedAt\":\"$WO_BASE_UPDATED_AT\"}]}")
echo "$RETRY_RESPONSE"
if echo "$RETRY_RESPONSE" | grep -q "ALREADY_APPLIED"; then
  echo "PASS: retried change was recognized as already applied (idempotent), not re-applied"
else
  echo "FAIL: expected ALREADY_APPLIED on retry"
  exit 1
fi

echo
echo "--- 12. Offline material + labor sync (additive, never conflicts) ---"
MAT_KEY=$(cat /proc/sys/kernel/random/uuid 2>/dev/null || echo "aaaaaaaa-bbbb-cccc-dddd-$(date +%s%N | tail -c 13)")
curl -s -X POST "$BASE/api/sync/push" -H "Authorization: Bearer $TECH" -H "Content-Type: application/json" \
  -d "{\"deviceId\":\"smoke-test-device\",\"changes\":[{\"idempotencyKey\":\"$MAT_KEY\",\"clientSeq\":2,\"entityType\":\"WORK_ORDER_MATERIAL\",\"clientChangedAt\":\"$CLIENT_CHANGED_AT\",\"workOrderId\":$WO_ID,\"itemDescription\":\"Smoke test gasket\",\"quantity\":1,\"unitCost\":9.5}]}"
echo
curl -s "$BASE/api/work-orders/$WO_ID/materials" -H "Authorization: Bearer $ADMIN"
echo

echo
echo "=================================================================="
echo "SMOKE TEST COMPLETE - ALL ASSERTIONS PASSED"
echo "=================================================================="
