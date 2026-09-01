package com.cmms.controller;

import com.cmms.reporting.MaintenanceCostSummaryDto;
import com.cmms.reporting.ReportingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @GetMapping("/costs-by-asset")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public List<MaintenanceCostSummaryDto> costsByAsset() {
        return reportingService.costSummaryByAsset();
    }
}
