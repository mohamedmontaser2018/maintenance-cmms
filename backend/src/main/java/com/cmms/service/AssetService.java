package com.cmms.service;

import com.cmms.audit.AuditAction;
import com.cmms.audit.AuditService;
import com.cmms.dto.asset.AssetCategoryRequest;
import com.cmms.dto.asset.AssetCategoryResponse;
import com.cmms.dto.asset.AssetLocationRequest;
import com.cmms.dto.asset.AssetLocationResponse;
import com.cmms.dto.asset.AssetMeterRequest;
import com.cmms.dto.asset.AssetMeterResponse;
import com.cmms.dto.asset.AssetRequest;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.entity.Asset;
import com.cmms.entity.AssetCategory;
import com.cmms.entity.AssetLocation;
import com.cmms.entity.AssetMeter;
import com.cmms.exception.ResourceNotFoundException;
import com.cmms.mapper.AssetMapper;
import com.cmms.repository.AssetCategoryRepository;
import com.cmms.repository.AssetLocationRepository;
import com.cmms.repository.AssetMeterRepository;
import com.cmms.repository.AssetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AssetService {

    private final AssetRepository assetRepository;
    private final AssetCategoryRepository categoryRepository;
    private final AssetLocationRepository locationRepository;
    private final AssetMeterRepository meterRepository;
    private final AssetMapper mapper;
    private final AuditService auditService;

    @Transactional
    public AssetCategoryResponse createCategory(AssetCategoryRequest request) {
        AssetCategory category = new AssetCategory();
        category.setName(request.name());
        category.setDescription(request.description());
        categoryRepository.save(category);
        return mapper.toResponse(category);
    }

    @Transactional(readOnly = true)
    public List<AssetCategoryResponse> listCategories() {
        return categoryRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public AssetLocationResponse createLocation(AssetLocationRequest request) {
        AssetLocation location = new AssetLocation();
        location.setCode(request.code());
        location.setName(request.name());
        if (request.parentLocationId() != null) {
            location.setParentLocation(locationRepository.findById(request.parentLocationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent location not found: " + request.parentLocationId())));
        }
        locationRepository.save(location);
        return mapper.toResponse(location);
    }

    @Transactional(readOnly = true)
    public List<AssetLocationResponse> listLocations() {
        return locationRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public AssetResponse createAsset(AssetRequest request) {
        Asset asset = new Asset();
        applyToAsset(asset, request);
        assetRepository.save(asset);
        auditService.record("Asset", asset.getId(), AuditAction.ASSET_CREATED, null, request);
        return mapper.toResponse(asset);
    }

    private void applyToAsset(Asset asset, AssetRequest request) {
        asset.setAssetTag(request.assetTag());
        asset.setName(request.name());
        asset.setCriticality(request.criticality() != null ? request.criticality() : "MEDIUM");
        asset.setManufacturer(request.manufacturer());
        asset.setModel(request.model());
        asset.setSerialNumber(request.serialNumber());
        asset.setInstallDate(request.installDate());
        if (request.categoryId() != null) {
            asset.setCategory(categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId())));
        }
        if (request.locationId() != null) {
            asset.setLocation(locationRepository.findById(request.locationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Location not found: " + request.locationId())));
        }
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> listAssets() {
        return assetRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AssetResponse getAsset(Long id) {
        return mapper.toResponse(findAsset(id));
    }

    Asset findAsset(Long id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));
    }

    @Transactional
    public AssetMeterResponse createMeter(Long assetId, AssetMeterRequest request) {
        Asset asset = findAsset(assetId);
        AssetMeter meter = new AssetMeter();
        meter.setAsset(asset);
        meter.setName(request.name());
        meter.setUnit(request.unit() != null ? request.unit() : "HOURS");
        meter.setMeterType(request.meterType() != null ? request.meterType() : "CUMULATIVE");
        meterRepository.save(meter);
        return mapper.toResponse(meter);
    }

    @Transactional(readOnly = true)
    public List<AssetMeterResponse> listMeters(Long assetId) {
        return meterRepository.findByAssetId(assetId).stream().map(mapper::toResponse).toList();
    }
}
