package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DashboardProgressViewQueryAdapter implements DashboardProgressViewQueryPort {

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());
    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public Map<Long, String> findActiveModuleNames(Long businessId) {
        List<Tuple> rows = queryFactory
                .select(nodeModule.id, nodeModule.name)
                .from(nodeModule)
                .where(
                        nodeModule.nodeBusinessId.eq(businessId),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse())
                .orderBy(nodeModule.name.asc())
                .fetch();
        Map<Long, String> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeModule.id), row.get(nodeModule.name));
        }
        return result;
    }

    @Override
    public SnapshotTotals findSnapshotTotals(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<Long> countExpr = nodeMeasure.id.countDistinct();
        NumberExpression<BigDecimal> potentialExpr = measurePotentialDetail.totalAmount.sum();
        Tuple row = baseMeasureToModuleQuery()
                .leftJoin(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue())
                .leftJoin(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(year))
                .select(countExpr, potentialExpr)
                .where(
                        snapshotScope(businessId, year),
                        effectiveFilterPredicate(effectiveFilter))
                .fetchOne();
        if (row == null) {
            return new SnapshotTotals(0L, BigDecimal.ZERO);
        }
        return new SnapshotTotals(toLong(row.get(countExpr)), nz(row.get(potentialExpr)));
    }

    @Override
    public List<CurrencyMonthlyAmountRow> findSnapshotMonthlyPotentialByCurrency(
            Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<BigDecimal> jan = measurePotentialDetail.amountJan.sum();
        NumberExpression<BigDecimal> feb = measurePotentialDetail.amountFeb.sum();
        NumberExpression<BigDecimal> mar = measurePotentialDetail.amountMar.sum();
        NumberExpression<BigDecimal> apr = measurePotentialDetail.amountApr.sum();
        NumberExpression<BigDecimal> may = measurePotentialDetail.amountMay.sum();
        NumberExpression<BigDecimal> jun = measurePotentialDetail.amountJun.sum();
        NumberExpression<BigDecimal> jul = measurePotentialDetail.amountJul.sum();
        NumberExpression<BigDecimal> aug = measurePotentialDetail.amountAug.sum();
        NumberExpression<BigDecimal> sep = measurePotentialDetail.amountSep.sum();
        NumberExpression<BigDecimal> oct = measurePotentialDetail.amountOct.sum();
        NumberExpression<BigDecimal> nov = measurePotentialDetail.amountNov.sum();
        NumberExpression<BigDecimal> dec = measurePotentialDetail.amountDec.sum();

        List<Tuple> rows = baseMeasureToModuleQuery()
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeMeasure.currencyCode, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(
                        snapshotScope(businessId, year),
                        effectiveFilterPredicate(effectiveFilter),
                        measurePotential.isActive.isTrue(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new CurrencyMonthlyAmountRow(
                        row.get(nodeMeasure.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    @Override
    public List<ModuleAggregateRow> findModuleAggregates(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<Long> countExpr = nodeMeasure.id.countDistinct();
        NumberExpression<BigDecimal> potentialExpr = measurePotentialDetail.totalAmount.sum();
        List<Tuple> rows = baseMeasureToModuleQuery()
                .leftJoin(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id), measurePotential.isActive.isTrue())
                .leftJoin(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id), measurePotentialDetail.year.eq(year))
                .select(nodeModule.id, nodeModule.name, countExpr, potentialExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(effectiveFilter), nodeModule.id.isNotNull())
                .groupBy(nodeModule.id, nodeModule.name)
                .fetch();
        return rows.stream()
                .map(row -> new ModuleAggregateRow(
                        row.get(nodeModule.id),
                        row.get(nodeModule.name),
                        toLong(row.get(countExpr)),
                        nz(row.get(potentialExpr))))
                .toList();
    }

    @Override
    public List<LevelAggregateRow> findLevelAggregates(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<Long> countExpr = nodeMeasure.id.countDistinct();
        NumberExpression<BigDecimal> potentialExpr = measurePotentialDetail.totalAmount.sum();
        List<Tuple> rows = baseMeasureToModuleQuery()
                .leftJoin(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id), measurePotential.isActive.isTrue())
                .leftJoin(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id), measurePotentialDetail.year.eq(year))
                .select(nodeMeasure.measureLevelCode, countExpr, potentialExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(effectiveFilter), nodeMeasure.measureLevelCode.in(LEVEL_CODES))
                .groupBy(nodeMeasure.measureLevelCode)
                .fetch();
        return rows.stream()
                .map(row -> new LevelAggregateRow(
                        row.get(nodeMeasure.measureLevelCode),
                        toLong(row.get(countExpr)),
                        nz(row.get(potentialExpr))))
                .toList();
    }

    @Override
    public List<ModuleMonthlyRow> findModuleMonthlyPotential(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<BigDecimal> jan = measurePotentialDetail.amountJan.sum();
        NumberExpression<BigDecimal> feb = measurePotentialDetail.amountFeb.sum();
        NumberExpression<BigDecimal> mar = measurePotentialDetail.amountMar.sum();
        NumberExpression<BigDecimal> apr = measurePotentialDetail.amountApr.sum();
        NumberExpression<BigDecimal> may = measurePotentialDetail.amountMay.sum();
        NumberExpression<BigDecimal> jun = measurePotentialDetail.amountJun.sum();
        NumberExpression<BigDecimal> jul = measurePotentialDetail.amountJul.sum();
        NumberExpression<BigDecimal> aug = measurePotentialDetail.amountAug.sum();
        NumberExpression<BigDecimal> sep = measurePotentialDetail.amountSep.sum();
        NumberExpression<BigDecimal> oct = measurePotentialDetail.amountOct.sum();
        NumberExpression<BigDecimal> nov = measurePotentialDetail.amountNov.sum();
        NumberExpression<BigDecimal> dec = measurePotentialDetail.amountDec.sum();

        List<Tuple> rows = baseMeasureToModuleQuery()
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeModule.id, nodeModule.name, nodeMeasure.currencyCode, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(
                        snapshotScope(businessId, year),
                        effectiveFilterPredicate(effectiveFilter),
                        nodeModule.id.isNotNull(),
                        measurePotential.isActive.isTrue(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeModule.id, nodeModule.name, nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new ModuleMonthlyRow(
                        row.get(nodeModule.id),
                        row.get(nodeModule.name),
                        row.get(nodeMeasure.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    @Override
    public List<LevelMonthlyRow> findLevelMonthlyPotential(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<BigDecimal> jan = measurePotentialDetail.amountJan.sum();
        NumberExpression<BigDecimal> feb = measurePotentialDetail.amountFeb.sum();
        NumberExpression<BigDecimal> mar = measurePotentialDetail.amountMar.sum();
        NumberExpression<BigDecimal> apr = measurePotentialDetail.amountApr.sum();
        NumberExpression<BigDecimal> may = measurePotentialDetail.amountMay.sum();
        NumberExpression<BigDecimal> jun = measurePotentialDetail.amountJun.sum();
        NumberExpression<BigDecimal> jul = measurePotentialDetail.amountJul.sum();
        NumberExpression<BigDecimal> aug = measurePotentialDetail.amountAug.sum();
        NumberExpression<BigDecimal> sep = measurePotentialDetail.amountSep.sum();
        NumberExpression<BigDecimal> oct = measurePotentialDetail.amountOct.sum();
        NumberExpression<BigDecimal> nov = measurePotentialDetail.amountNov.sum();
        NumberExpression<BigDecimal> dec = measurePotentialDetail.amountDec.sum();

        List<Tuple> rows = baseMeasureToModuleQuery()
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeMeasure.measureLevelCode, nodeMeasure.currencyCode, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(
                        snapshotScope(businessId, year),
                        effectiveFilterPredicate(effectiveFilter),
                        nodeMeasure.measureLevelCode.in(LEVEL_CODES),
                        measurePotential.isActive.isTrue(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeMeasure.measureLevelCode, nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new LevelMonthlyRow(
                        row.get(nodeMeasure.measureLevelCode),
                        row.get(nodeMeasure.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    private BooleanExpression snapshotScope(Long businessId, int year) {
        return nodeMeasure.nodeBusinessId.eq(businessId)
                .and(nodeMeasure.startYear.isNotNull())
                .and(nodeMeasure.endYear.isNotNull())
                .and(nodeMeasure.startYear.loe(year))
                .and(nodeMeasure.endYear.goe(year))
                .and(nodeInitiative.isTmp.isFalse())
                .and(nodeMeasure.measureStatusCode.notIn(SNAPSHOT_EXCLUDED_STATUS))
                .and(nodeMeasure.isActive.isTrue());
    }

    private BooleanExpression effectiveFilterPredicate(EffectiveFilter effectiveFilter) {
        if (effectiveFilter == null || effectiveFilter.getType() == null || effectiveFilter.getType() == FilterType.NONE) {
            return null;
        }
        Long id = effectiveFilter.getId();
        if (id == null) {
            return null;
        }
        return switch (effectiveFilter.getType()) {
            case INITIATIVE -> nodeInitiative.id.eq(id);
            case PROJECT -> nodeProject.id.eq(id);
            case WORKSTREAM -> nodeWorkstream.id.eq(id);
            case MODULE -> nodeModule.id.eq(id);
            case NONE -> null;
        };
    }

    private JPAQuery<?> baseMeasureToModuleQuery() {
        return queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                // Resolve to a single workstream path:
                // initiative.nodeWorkstreamId first, otherwise project.nodeWorkstreamId.
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId.coalesce(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private long toLong(Number value) {
        return value == null ? 0L : value.longValue();
    }
}
