# Maintenance CMMS

An offline-first Computerized Maintenance Management System (CMMS) for field
technicians: assets, meters, preventive-maintenance schedules, and work
orders, built with Spring Boot (API), Next.js (web admin), Flutter (mobile),
and **PostgreSQL**. Full RBAC/audit scaffolding matches the spec's broader
entity list, but the built-out logic focuses on two things done properly
rather than a shallow CRUD pass across everything: genuine offline mobile
sync with idempotent, documented conflict resolution, and race-free
usage-based PM scheduling.

## Why this project

A field technician's phone does not always have signal — in a basement
mechanical room, an elevator shaft, or a rural site. A CMMS that only "works"
online is not actually usable by the people it's built for. This project's
two core design decisions live in
[`SyncService`](backend/src/main/java/com/cmms/service/SyncService.java) and
[`MeterReadingService`](backend/src/main/java/com/cmms/service/MeterReadingService.java).

### 1. Offline sync: idempotent apply + a documented conflict policy

The Flutter app keeps a **real local SQLite database** (`sqflite`, backed by
the actual sqlite3 C library — not an in-memory fake) of the technician's
assigned work orders. Every offline action — recording labor, adding a
material, recording a meter reading, completing a work order — is a pure
local SQL write, queued into an `outbox_changes` table with a **client-
generated idempotency key (UUID)** the moment the technician makes the edit.
None of this touches the network. When connectivity returns, the app POSTs
the queued batch to `/api/sync/push`.

Two correctness problems had to be solved for that endpoint, not just the
happy path:

**Idempotent replay.** A sync request can be retried after a dropped
connection — the client never received the first response, so it resubmits
the *exact same* batch, same idempotency keys. `sync_applied_changes`
(`UNIQUE(idempotency_key)`) is the authoritative ledger of every change ever
applied; before applying anything, `SyncService.applyChange()` checks it
first. A replayed key comes back `ALREADY_APPLIED` and is not re-applied.
Tested for real in
[`SyncIdempotencyTest`](backend/src/test/java/com/cmms/service/SyncIdempotencyTest.java):
the same queued material change is pushed three times (once, then two
retries) and the material row exists exactly once.

**Conflict policy: field-level last-write-wins, evaluated only when a real
conflict exists, never silent.** A work order's `status` (and other shared
fields) can be changed by BOTH a dispatcher on the web and a technician
offline on mobile. Every `WORK_ORDER_STATUS` sync change carries
`baseUpdatedAt` — the server's `updated_at` the mobile app had cached when it
went offline. At sync time:

1. If the work order's *current* `updated_at` still equals `baseUpdatedAt`,
   nothing changed server-side while the technician was offline — apply
   directly, no conflict.
2. If it's later, the row *was* edited server-side during the offline
   window — a genuine conflict. Resolve it by comparing two wall-clock
   timestamps: the technician's on-device edit time (`clientChangedAt`) vs.
   the server edit's persisted time (the work order's `updated_at`).
   Whichever is **later wins**. The losing value is **never silently
   dropped** — a `sync_conflicts` row records both values, the winner, both
   timestamps, and the device id, and an `audit_logs` entry is written too,
   so a conflict is always visible for manual review even when it resolved
   automatically.
3. Additive records — materials, labor, meter readings — are inserts, not
   overwrites of existing server state. They are never subject to conflict;
   they're always applied (subject only to the idempotency check above).

Tested for real, both directions, in
[`SyncConflictResolutionTest`](backend/src/test/java/com/cmms/service/SyncConflictResolutionTest.java):
a work order is edited server-side by a dispatcher while "offline," then a
mobile status change is synced with a `clientChangedAt` deliberately later
(client wins — server's value is discarded but shows up in `sync_conflicts`)
and deliberately earlier (server wins — client's `COMPLETED` value is
discarded but likewise recorded, never lost), plus a no-conflict case
proving a clean offline edit applies directly when nothing changed
server-side.

The Flutter side proves the *offline* half for real in
[`local_round_trip_test.dart`](mobile/test/core/db/local_round_trip_test.dart):
a real SQLite database (via `sqflite_common_ffi`, the actual sqlite3 library
running on the host instead of a phone — not a mock) is written to and read
back from with **zero network calls anywhere in the test file** — caching
work orders, completing one offline, adding material/labor offline, and
proving the local schema enforces the same `UNIQUE(idempotency_key)`
invariant the server does.

### 2. Usage-based PM: exactly one work order per threshold crossing

A `maintenance_schedules` row can be usage-based ("generate a PM work order
every 500 meter units") instead of calendar-based. Recording a meter reading
must atomically check whether the threshold has been crossed since the last
trigger and, if so, create **exactly one** new work order — not zero, and
critically not two if two readings race. `MeterReadingService` guards this
with a pessimistic row lock
([`MaintenanceScheduleRepository#findByIdForUpdate`](backend/src/main/java/com/cmms/repository/MaintenanceScheduleRepository.java)):
two near-simultaneous readings against the same schedule serialize on that
row. The first transaction to acquire the lock evaluates the crossing against
the current baseline and, if it crosses, advances the baseline *before*
releasing the lock — so the second transaction, once unblocked, evaluates
against the now-advanced baseline instead of a stale one.

Tested for real (real threads, real transactions, real Postgres locking, not
simulated) in
[`MeterReadingPmTriggerConcurrencyTest`](backend/src/test/java/com/cmms/service/MeterReadingPmTriggerConcurrencyTest.java):
two threads race to record the *same* threshold-crossing reading against the
same meter; exactly one PM work order is created.

## Architecture

```
maintenance-cmms/
├── backend/    Spring Boot 4 (Java 22) REST API + Flyway + PostgreSQL
├── frontend/   Next.js 16 (App Router, TypeScript, Tailwind) web admin
├── mobile/     Flutter (Riverpod) app — offline-first, local SQLite, sync engine
└── docker-compose.yml
```

### Backend package layout (`backend/src/main/java/com/cmms`)

```
config/         Spring Security, JPA auditing (incl. a UTC-forcing DateTimeProvider - see note below)
security/       JWT issuing/parsing, UserDetailsService, auth filter
controller/     Thin REST controllers - no business logic
service/        AssetService, MaintenanceProgramService, WorkOrderService,
                MeterReadingService (the PM-trigger race guard), SyncService (the sync engine)
repository/     Spring Data JPA + the two pessimistic-lock queries the concurrency guarantees rely on
entity/         JPA entities (full schema - see below)
dto/            Request/response records
mapper/         Entity -> DTO mapping
validation/     Bean Validation + one custom class-level validator (CALENDAR vs METER schedule fields)
exception/      Domain exceptions + a single @RestControllerAdvice
specification/  JPA Specifications for work order list filtering
audit/          AuditService - writes a real audit_logs row in the SAME transaction as the change it records
notification/   Structured-log notification hook (see note below)
integration/    Seam for a push-notification provider (see note below)
reporting/      Maintenance cost summary report
```

Request lifecycle: **Controller → DTO validation → Service → business rules
→ Repository → PostgreSQL.** Controllers never touch entities or write
business logic directly.

**A subtle real bug this project hit and fixed:** Spring Data JPA's default
audit `DateTimeProvider` stamps `created_at`/`updated_at` with
`LocalDateTime.now()` in the JVM's *system* default zone. `hibernate.jdbc.
time_zone=UTC` then binds that value to the `TIMESTAMPTZ` column *as if* it
were already UTC — on a machine not running in UTC, every audit timestamp is
silently skewed by the system's offset. Since `SyncService`'s conflict
resolution compares these timestamps as true UTC instants against
client-supplied values, that skew corrupted the last-write-wins comparison
(caught by `SyncConflictResolutionTest` failing locally, since this machine
runs UTC+3). Fixed with a custom `DateTimeProvider` bean
(`LocalDateTime.now(ZoneOffset.UTC)`) in
[`JpaAuditingConfig`](backend/src/main/java/com/cmms/config/JpaAuditingConfig.java) -
worth calling out because it is exactly the kind of bug that only shows up
once you actually run tests with real timestamp comparisons, not one you'd
catch by reading the code.

### Schema

Every business table carries `id, created_at, created_by, updated_at,
updated_by, status, version` (the last two via Spring Data JPA auditing +
`@Version` for optimistic locking). `audit_logs` and the sync ledger tables
(`sync_applied_changes`, `sync_conflicts`) are the documented exception -
append-only, no status/version of their own. The full entity model from the
spec is implemented as real Flyway-migrated tables: `users, roles,
permissions, user_roles, role_permissions, refresh_tokens, sync_devices,
audit_logs, asset_categories, asset_locations, assets, asset_meters,
failure_codes, maintenance_programs, maintenance_schedules, work_requests,
work_orders, work_order_operations, work_order_materials,
work_order_resources, failure_events, meter_readings, maintenance_costs,
sync_applied_changes, sync_conflicts` (see migrations in
[`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration)).

### RBAC

Real permission codes (`ASSET_MANAGE`, `PROGRAM_MANAGE`, `WORK_ORDER_MANAGE`,
`WORK_ORDER_EXECUTE`, `SYNC_PUSH`, `REPORT_VIEW`, `AUDIT_VIEW`,
`USER_MANAGE`) are checked with `@PreAuthorize("hasAuthority('...')")` at the
controller/service layer, never `if (user.isAdmin())`. Four roles: `ADMIN`
(everything), `DISPATCHER` (web - assigns/manages work orders and PM
schedules), `TECHNICIAN` (mobile - executes work orders, pushes syncs),
`VIEWER` (read-only reports/audit).

## What was scoped out, and why

The full CMMS domain includes work request triage/approval, spare-parts
inventory management, vendor/contractor management, and a reliability
analytics module (MTBF/MTTR). Building all of that shallowly produces
exactly what a portfolio shouldn't have: untested surface area. This build
implements the complete Location → Asset → Program → Schedule → Work Order →
Operations/Materials/Labor → Completion flow, both calendar- and
usage-triggered PM, and the full offline-sync/conflict story - fully, with
real concurrency and idempotency tests against real Postgres - and stops
there. Work requests exist as a real table/entity but only a minimal
service/controller (create + list); there's no approval workflow on top of
them. `notification/` and `integration/` are real, wired hook points (a
structured log line and an interface, respectively) rather than an actual
push-notification provider, since neither could be meaningfully tested
against real infrastructure in this build.

The mobile app is scoped to **the offline-capable technician workflow**:
view assigned work orders, record labor/materials/meter readings, complete
a work order, and sync - all fully implemented, all offline-capable. It does
not include asset/program/schedule management (desk-bound work, fully
covered by the web admin instead).

## Running locally

### Docker Compose (Postgres + backend + frontend)

```bash
docker compose up --build
# backend:  http://localhost:8080
# frontend: http://localhost:3000
```

### Native (what this build was actually developed/tested against)

```bash
# 1. Postgres: create maintenance_cmms / maintenance_cmms_test databases + a
#    maintenance_cmms role (see backend/src/main/resources/application.yml
#    for the exact env vars)

# 2. Backend
cd backend
./gradlew bootRun            # Flyway migrates + seeds RBAC/demo users automatically

# 3. Web
cd frontend
npm install
npm run dev                  # http://localhost:3000, talks to the API at NEXT_PUBLIC_API_BASE_URL (default http://localhost:8080)

# 4. Mobile
cd mobile
flutter pub get
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080/api   # 10.0.2.2 = Android emulator's host loopback
```

Seed users (demo credentials only): `admin`/`Admin@123` (all permissions),
`dispatcher1`/`Manager@123` (ASSET_MANAGE, PROGRAM_MANAGE, WORK_ORDER_MANAGE,
REPORT_VIEW, AUDIT_VIEW), `tech1` and `tech2`/`Member@123`
(WORK_ORDER_EXECUTE, SYNC_PUSH - the mobile app's users).

## Tests

Backend tests run against a **real PostgreSQL database**
(`maintenance_cmms_test`) - not H2, not mocks - via `./gradlew test`:

- `MeterReadingPmTriggerConcurrencyTest` - the usage-based PM centerpiece:
  two real threads, two real transactions, one meter, exactly one work order
  per threshold crossing.
- `SyncIdempotencyTest` - the same queued sync change submitted three times
  (one push, two retries) is applied exactly once.
- `SyncConflictResolutionTest` - three scenarios: offline edit later than a
  concurrent server edit (client wins, server value logged not lost),
  offline edit earlier (server wins, client value logged not lost), and no
  concurrent server edit at all (clean apply, no conflict).
- `WorkOrderFlowTest` - the full Location → Asset → Work Order → Materials/
  Labor → Completion flow end to end.
- `AuthenticationFlowTest` - login, role-scoped permissions, refresh-token
  rotation and reuse rejection.

```bash
cd backend && ./gradlew test
```

A full curl-based end-to-end walkthrough - create asset + usage-based PM
schedule, record two concurrent meter readings crossing the threshold
(verify exactly one work order), then simulate an offline technician edit
racing a concurrent server-side edit and sync it (verify the conflict
resolves per the documented policy), then prove sync idempotency by
resubmitting the same batch - lives in
[`smoke_test.sh`](smoke_test.sh) - run it against a locally running backend
(`./gradlew bootRun`) with `bash smoke_test.sh`.

Frontend: `cd frontend && npm run build && npm run lint`.

Mobile: `cd mobile && flutter analyze && flutter test` -
[`local_round_trip_test.dart`](mobile/test/core/db/local_round_trip_test.dart)
is the real local-SQLite test (via `sqflite_common_ffi`, zero network calls);
[`outbox_change_json_test.dart`](mobile/test/core/db/outbox_change_json_test.dart)
pins the exact JSON contract the sync engine sends against the backend's
`SyncChangeDto`.

## Tech stack

**Backend:** Java 22, Spring Boot 4, Spring Security + JWT (jjwt) + refresh
tokens, Spring Data JPA (Hibernate), Flyway, PostgreSQL, springdoc-openapi
(Swagger UI at `/swagger-ui.html`), Gradle.
**Web:** Next.js 16 (App Router), TypeScript, Tailwind CSS.
**Mobile:** Flutter, Riverpod, `sqflite` (+ `sqflite_common_ffi` for tests),
`http`, `uuid`.
**Infra:** Docker + docker-compose, GitHub Actions CI (Postgres service
container for the backend job, pinned Flutter version for the mobile job).

## Project status

Portfolio/demo project. `JWT_SECRET` and database credentials in
`application.yml`/`docker-compose.yml` are dev-only placeholders and must be
replaced via environment variables for any real deployment.
