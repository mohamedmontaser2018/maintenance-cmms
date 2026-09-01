package com.cmms.dto.asset;

import java.math.BigDecimal;

public record AssetMeterResponse(
        Long id,
        Long assetId,
        String name,
        String unit,
        String meterType,
        BigDecimal currentReading,
        String status
) {
}
