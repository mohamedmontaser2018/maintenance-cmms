package com.cmms.controller;

import com.cmms.dto.asset.AssetCategoryRequest;
import com.cmms.dto.asset.AssetCategoryResponse;
import com.cmms.dto.asset.AssetLocationRequest;
import com.cmms.dto.asset.AssetLocationResponse;
import com.cmms.dto.asset.AssetMeterRequest;
import com.cmms.dto.asset.AssetMeterResponse;
import com.cmms.dto.asset.AssetRequest;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.service.AssetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AssetController {

    private final AssetService assetService;

    @PostMapping("/asset-categories")
    @PreAuthorize("hasAuthority('ASSET_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssetCategoryResponse createCategory(@Valid @RequestBody AssetCategoryRequest request) {
        return assetService.createCategory(request);
    }

    @GetMapping("/asset-categories")
    public List<AssetCategoryResponse> listCategories() {
        return assetService.listCategories();
    }

    @PostMapping("/asset-locations")
    @PreAuthorize("hasAuthority('ASSET_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssetLocationResponse createLocation(@Valid @RequestBody AssetLocationRequest request) {
        return assetService.createLocation(request);
    }

    @GetMapping("/asset-locations")
    public List<AssetLocationResponse> listLocations() {
        return assetService.listLocations();
    }

    @PostMapping("/assets")
    @PreAuthorize("hasAuthority('ASSET_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssetResponse createAsset(@Valid @RequestBody AssetRequest request) {
        return assetService.createAsset(request);
    }

    @GetMapping("/assets")
    public List<AssetResponse> listAssets() {
        return assetService.listAssets();
    }

    @GetMapping("/assets/{id}")
    public AssetResponse getAsset(@PathVariable Long id) {
        return assetService.getAsset(id);
    }

    @PostMapping("/assets/{id}/meters")
    @PreAuthorize("hasAuthority('ASSET_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssetMeterResponse createMeter(@PathVariable Long id, @Valid @RequestBody AssetMeterRequest request) {
        return assetService.createMeter(id, request);
    }

    @GetMapping("/assets/{id}/meters")
    public List<AssetMeterResponse> listMeters(@PathVariable Long id) {
        return assetService.listMeters(id);
    }
}
