package com.cmms.dto.program;

public record MaintenanceProgramResponse(
        Long id,
        String name,
        String description,
        Long assetCategoryId,
        String status
) {
}
