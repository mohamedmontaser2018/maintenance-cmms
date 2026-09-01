package com.cmms.mapper;

import com.cmms.dto.asset.AssetCategoryResponse;
import com.cmms.dto.asset.AssetLocationResponse;
import com.cmms.dto.asset.AssetMeterResponse;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.entity.Asset;
import com.cmms.entity.AssetCategory;
import com.cmms.entity.AssetLocation;
import com.cmms.entity.AssetMeter;
import org.springframework.stereotype.Component;

@Component
public class AssetMapper {

    public AssetCategoryResponse toResponse(AssetCategory category) {
        return new AssetCategoryResponse(category.getId(), category.getName(), category.getDescription(), category.getStatus());
    }

    public AssetLocationResponse toResponse(AssetLocation location) {
        return new AssetLocationResponse(
                location.getId(),
                location.getCode(),
                location.getName(),
                location.getParentLocation() != null ? location.getParentLocation().getId() : null,
                location.getStatus());
    }

    public AssetResponse toResponse(Asset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getAssetTag(),
                asset.getName(),
                asset.getCategory() != null ? asset.getCategory().getId() : null,
                asset.getCategory() != null ? asset.getCategory().getName() : null,
                asset.getLocation() != null ? asset.getLocation().getId() : null,
                asset.getLocation() != null ? asset.getLocation().getName() : null,
                asset.getCriticality(),
                asset.getManufacturer(),
                asset.getModel(),
                asset.getSerialNumber(),
                asset.getInstallDate(),
                asset.getStatus(),
                asset.getVersion());
    }

    public AssetMeterResponse toResponse(AssetMeter meter) {
        return new AssetMeterResponse(
                meter.getId(),
                meter.getAsset().getId(),
                meter.getName(),
                meter.getUnit(),
                meter.getMeterType(),
                meter.getCurrentReading(),
                meter.getStatus());
    }
}
