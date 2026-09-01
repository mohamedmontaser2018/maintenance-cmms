package com.cmms.reporting;

import com.cmms.entity.Asset;
import com.cmms.entity.MaintenanceCost;
import com.cmms.repository.MaintenanceCostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportingService {

    private final MaintenanceCostRepository maintenanceCostRepository;

    @Transactional(readOnly = true)
    public List<MaintenanceCostSummaryDto> costSummaryByAsset() {
        Map<Long, Accumulator> byAsset = new LinkedHashMap<>();

        for (MaintenanceCost cost : maintenanceCostRepository.findAll()) {
            Asset asset = cost.getWorkOrder().getAsset();
            Accumulator acc = byAsset.computeIfAbsent(asset.getId(), id -> new Accumulator(asset));
            switch (cost.getCostType()) {
                case "LABOR" -> acc.labor = acc.labor.add(cost.getAmount());
                case "MATERIAL" -> acc.material = acc.material.add(cost.getAmount());
                default -> acc.other = acc.other.add(cost.getAmount());
            }
            acc.workOrderIds.add(cost.getWorkOrder().getId());
        }

        List<MaintenanceCostSummaryDto> result = new ArrayList<>();
        for (Accumulator acc : byAsset.values()) {
            BigDecimal total = acc.labor.add(acc.material).add(acc.other);
            result.add(new MaintenanceCostSummaryDto(
                    acc.asset.getId(), acc.asset.getAssetTag(), acc.labor, acc.material, acc.other, total,
                    acc.workOrderIds.size()));
        }
        return result;
    }

    private static final class Accumulator {
        final Asset asset;
        BigDecimal labor = BigDecimal.ZERO;
        BigDecimal material = BigDecimal.ZERO;
        BigDecimal other = BigDecimal.ZERO;
        final java.util.Set<Long> workOrderIds = new java.util.HashSet<>();

        Accumulator(Asset asset) {
            this.asset = asset;
        }
    }
}
