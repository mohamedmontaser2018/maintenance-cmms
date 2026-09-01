package com.cmms.controller;

import com.cmms.dto.sync.SyncPushRequest;
import com.cmms.dto.sync.SyncPushResponse;
import com.cmms.security.AppUserPrincipal;
import com.cmms.service.SyncService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Mobile offline outbox sync endpoint - see SyncService for the idempotency
 *  and conflict-resolution design this endpoint implements. */
@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
public class SyncController {

    private final SyncService syncService;

    @PostMapping("/push")
    @PreAuthorize("hasAuthority('SYNC_PUSH')")
    public SyncPushResponse push(@Valid @RequestBody SyncPushRequest request,
                                  @AuthenticationPrincipal AppUserPrincipal principal) {
        return syncService.push(request, principal.getUserId());
    }
}
