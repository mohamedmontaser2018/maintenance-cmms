package com.cmms.dto.sync;

import java.util.List;

public record SyncPushResponse(
        List<SyncChangeResult> results
) {
}
