package com.cmms.audit;

public final class AuditAction {
    public static final String ASSET_CREATED = "ASSET_CREATED";
    public static final String SCHEDULE_CREATED = "SCHEDULE_CREATED";
    public static final String WORK_ORDER_CREATED = "WORK_ORDER_CREATED";
    public static final String WORK_ORDER_UPDATED = "WORK_ORDER_UPDATED";
    public static final String WORK_ORDER_COMPLETED = "WORK_ORDER_COMPLETED";
    public static final String WORK_ORDER_AUTO_GENERATED = "WORK_ORDER_AUTO_GENERATED";
    public static final String METER_READING_RECORDED = "METER_READING_RECORDED";
    public static final String SYNC_CHANGE_APPLIED = "SYNC_CHANGE_APPLIED";
    public static final String SYNC_CHANGE_REPLAYED = "SYNC_CHANGE_REPLAYED";
    public static final String SYNC_CONFLICT_DETECTED = "SYNC_CONFLICT_DETECTED";

    private AuditAction() {
    }
}
