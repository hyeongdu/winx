package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.application.model.ShortfallResult;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardHighRiskMeasuresQueryPort;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DashboardShortfallCalculator {

    public List<ShortfallResult> calculateTopShortfalls(
            List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> planRows,
            List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> potentialRows,
            DashboardCurrencyConverter.RequestContext fx,
            int size) {

        Map<Long, BigDecimal> annualPlanByMeasure = aggregateAnnual(planRows, fx);
        Map<Long, BigDecimal> annualPotentialByMeasure = aggregateAnnual(potentialRows, fx);
        Map<Long, Metadata> metadataByMeasure = collectMetadata(planRows, potentialRows);

        return metadataByMeasure.values().stream()
                .map(meta -> {
                    BigDecimal annualPlan = annualPlanByMeasure.getOrDefault(meta.nodeMeasureId(), BigDecimal.ZERO);
                    BigDecimal annualPotential = annualPotentialByMeasure.getOrDefault(meta.nodeMeasureId(), BigDecimal.ZERO);
                    return new ShortfallResult(
                            meta.nodeMeasureId(),
                            meta.trackingId(),
                            meta.moduleName(),
                            meta.measureName(),
                            meta.ownerId(),
                            meta.isSecure(),
                            null,
                            annualPlan,
                            annualPotential);
                })
                .filter(result -> result.annualDiff().compareTo(BigDecimal.ZERO) < 0)
                .sorted((a, b) -> {
                    int diffCompare = a.annualDiff().compareTo(b.annualDiff());
                    if (diffCompare != 0) {
                        return diffCompare;
                    }
                    return a.nodeMeasureId().compareTo(b.nodeMeasureId());
                })
                .limit(size)
                .toList();
    }

    private Map<Long, BigDecimal> aggregateAnnual(
            List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> rows,
            DashboardCurrencyConverter.RequestContext fx) {
        Map<Long, BigDecimal> annualByMeasure = new HashMap<>();
        for (DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow row : rows) {
            BigDecimal convertedAnnual = sum(fx.convertMonthly(row.getCurrencyCode(), row.monthlyValues()));
            annualByMeasure.merge(row.getNodeMeasureId(), convertedAnnual, BigDecimal::add);
        }
        return annualByMeasure;
    }

    private Map<Long, Metadata> collectMetadata(
            List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> planRows,
            List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> potentialRows) {
        Map<Long, Metadata> metadataByMeasure = new HashMap<>();
        for (DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow row : planRows) {
            metadataByMeasure.putIfAbsent(row.getNodeMeasureId(), Metadata.from(row));
        }
        for (DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow row : potentialRows) {
            metadataByMeasure.putIfAbsent(row.getNodeMeasureId(), Metadata.from(row));
        }
        return metadataByMeasure;
    }

    private BigDecimal sum(List<BigDecimal> values) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal value : values) {
            total = total.add(nz(value));
        }
        return total;
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record Metadata(
            Long nodeMeasureId,
            String trackingId,
            String moduleName,
            String measureName,
            Long ownerId,
            Boolean isSecure) {
        private static Metadata from(DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow row) {
            return new Metadata(
                    row.getNodeMeasureId(),
                    row.getTrackingId(),
                    row.getModuleName(),
                    row.getMeasureName(),
                    row.getOwnerId(),
                    row.getIsSecure());
        }
    }
}
