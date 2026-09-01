package com.cmms.dto.asset;

import jakarta.validation.constraints.NotBlank;

public record AssetLocationRequest(
        @NotBlank String code,
        @NotBlank String name,
        Long parentLocationId
) {
}
