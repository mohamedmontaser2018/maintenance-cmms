package com.cmms.dto.asset;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record AssetRequest(
        @NotBlank String assetTag,
        @NotBlank String name,
        Long categoryId,
        Long locationId,
        String criticality,
        String manufacturer,
        String model,
        String serialNumber,
        LocalDate installDate
) {
}
