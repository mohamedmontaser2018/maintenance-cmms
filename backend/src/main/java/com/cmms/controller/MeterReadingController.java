package com.cmms.controller;

import com.cmms.dto.workorder.MeterReadingRequest;
import com.cmms.dto.workorder.MeterReadingResponse;
import com.cmms.security.AppUserPrincipal;
import com.cmms.service.MeterReadingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/asset-meters")
@RequiredArgsConstructor
public class MeterReadingController {

    private final MeterReadingService meterReadingService;

    @PostMapping("/{meterId}/readings")
    @PreAuthorize("hasAnyAuthority('WORK_ORDER_EXECUTE','ASSET_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public MeterReadingResponse recordReading(@PathVariable Long meterId,
                                               @Valid @RequestBody MeterReadingRequest request,
                                               @AuthenticationPrincipal AppUserPrincipal principal) {
        Long userId = principal != null ? principal.getUserId() : null;
        return meterReadingService.recordReading(meterId, request, userId, "WEB");
    }

    @GetMapping("/{meterId}/readings")
    public List<MeterReadingResponse> listReadings(@PathVariable Long meterId) {
        return meterReadingService.listReadings(meterId);
    }
}
