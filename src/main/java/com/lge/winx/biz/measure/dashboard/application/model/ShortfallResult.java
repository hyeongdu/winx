package com.lge.winx.biz.measure.dashboard.application.model;

import java.math.BigDecimal;

public record ShortfallResult(
        Long nodeMeasureId,
        String trackingId,
        String moduleName,
        String measureName,
        Long ownerId,
        Boolean isSecure,
        String ownerName,
        BigDecimal annualPlan,
        BigDecimal annualPotential) {

    public BigDecimal annualDiff() {
        return annualPotential.subtract(annualPlan);
    }
}

