package com.cmms.dto.asset;

public record AssetCategoryResponse(
        Long id,
        String name,
        String description,
        String status
) {
}
