package com.cmms.dto.asset;

import jakarta.validation.constraints.NotBlank;

public record AssetCategoryRequest(
        @NotBlank String name,
        String description
) {
}
