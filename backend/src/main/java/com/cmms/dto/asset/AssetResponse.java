package com.cmms.dto.asset;

import java.time.LocalDate;

public record AssetResponse(
        Long id,
        String assetTag,
        String name,
        Long categoryId,
        String categoryName,
        Long locationId,
        String locationName,
        String criticality,
        String manufacturer,
        String model,
        String serialNumber,
        LocalDate installDate,
        String status,
        Long version
) {
}
