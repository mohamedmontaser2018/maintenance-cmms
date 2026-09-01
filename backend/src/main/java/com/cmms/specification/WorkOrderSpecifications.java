package com.cmms.specification;

import com.cmms.entity.WorkOrder;
import org.springframework.data.jpa.domain.Specification;

/** Dynamic filters for the work order list / technician "my work orders" screen. */
public final class WorkOrderSpecifications {

    private WorkOrderSpecifications() {
    }

    public static Specification<WorkOrder> hasStatus(String status) {
        return (root, query, cb) -> status == null ? cb.conjunction() : cb.equal(root.get("status"), status);
    }

    public static Specification<WorkOrder> assignedTo(Long userId) {
        return (root, query, cb) -> userId == null ? cb.conjunction() : cb.equal(root.get("assignedTo").get("id"), userId);
    }

    public static Specification<WorkOrder> forAsset(Long assetId) {
        return (root, query, cb) -> assetId == null ? cb.conjunction() : cb.equal(root.get("asset").get("id"), assetId);
    }
}
