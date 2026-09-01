package com.cmms.controller;

import com.cmms.dto.program.MaintenanceProgramRequest;
import com.cmms.dto.program.MaintenanceProgramResponse;
import com.cmms.dto.program.MaintenanceScheduleRequest;
import com.cmms.dto.program.MaintenanceScheduleResponse;
import com.cmms.service.MaintenanceProgramService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MaintenanceProgramController {

    private final MaintenanceProgramService programService;

    @PostMapping("/maintenance-programs")
    @PreAuthorize("hasAuthority('PROGRAM_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceProgramResponse createProgram(@Valid @RequestBody MaintenanceProgramRequest request) {
        return programService.createProgram(request);
    }

    @GetMapping("/maintenance-programs")
    public List<MaintenanceProgramResponse> listPrograms() {
        return programService.listPrograms();
    }

    @PostMapping("/maintenance-schedules")
    @PreAuthorize("hasAuthority('PROGRAM_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceScheduleResponse createSchedule(@Valid @RequestBody MaintenanceScheduleRequest request) {
        return programService.createSchedule(request);
    }

    @GetMapping("/maintenance-schedules")
    public List<MaintenanceScheduleResponse> listSchedules() {
        return programService.listSchedules();
    }

    @GetMapping("/maintenance-schedules/{id}")
    public MaintenanceScheduleResponse getSchedule(@PathVariable Long id) {
        return programService.getSchedule(id);
    }
}
