package com.cmms.dto.sync;

import java.util.UUID;

/**
 * result is one of: APPLIED, ALREADY_APPLIED (idempotent replay - the same
 * idempotencyKey was seen before, so this submission had no effect),
 * CONFLICT_CLIENT_WON, CONFLICT_SERVER_WON, ERROR.
 */
public record SyncChangeResult(
        UUID idempotencyKey,
        String result,
        String message,
        Long entityId
) {
}
