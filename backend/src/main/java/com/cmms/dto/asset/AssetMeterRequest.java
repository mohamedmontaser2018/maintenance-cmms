package com.cmms.dto.asset;

import jakarta.validation.constraints.NotBlank;

public record AssetMeterRequest(
        @NotBlank String name,
        String unit,
        String meterType
) {
}
