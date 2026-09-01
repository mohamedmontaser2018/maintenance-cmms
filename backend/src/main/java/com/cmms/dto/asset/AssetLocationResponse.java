package com.cmms.dto.asset;

public record AssetLocationResponse(
        Long id,
        String code,
        String name,
        Long parentLocationId,
        String status
) {
}
