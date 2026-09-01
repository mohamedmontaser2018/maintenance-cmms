package com.cmms.dto.program;

import jakarta.validation.constraints.NotBlank;

public record MaintenanceProgramRequest(
        @NotBlank String name,
        String description,
        Long assetCategoryId
) {
}
