package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission.measureSubmission;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasureHistory.nodeMeasureHistory;

import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardMeasureQueryPort;
import com.lge.winx.biz.moduletarget.persistence.entity.QModuleTarget;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DashboardMeasureQueryAdapter implements DashboardMeasureQueryPort {

    // Ready(04)는 스냅샷 모집단에서 제외한다.
    // Ready -> START(00) 전환 시점(CHANGE_STATUS)은 MoM 유입(+1)으로 반영한다.
    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());
    private static final List<String> DASHBOARD_LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public List<CurrencyMonthlyAmountRow> findSnapshotPotentialByCurrency(Long businessId, int year) {
        return findPotentialRowsByCurrency(year, snapshotScope(nodeMeasure, businessId, year));
    }

    @Override
    public List<CurrencyMonthlyAmountRow> findSnapshotPotentialByOwnerAndCurrency(Long businessId, int year, Long ownerId) {
        return findPotentialRowsByCurrency(
                year,
                snapshotScope(nodeMeasure, businessId, year),
                nodeMeasure.measureOwnerId.eq(ownerId));
    }

    private List<CurrencyMonthlyAmountRow> findPotentialRowsByCurrency(int year, BooleanExpression... where) {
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

        List<Tuple> rows = queryFactory
                .select(nodeMeasure.currencyCode, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .from(nodeMeasure)
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .where(where)
                .where(measurePotential.isActive.isTrue(), measurePotentialDetail.year.eq(year))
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
    public List<CurrencyMonthlyAmountRow> findModuleTargetMonthlyTotal(Long businessId, int year) {
        QModuleTarget moduleTarget = QModuleTarget.moduleTarget;
        NumberExpression<BigDecimal> jan = moduleTarget.amountJan.sum();
        NumberExpression<BigDecimal> feb = moduleTarget.amountFeb.sum();
        NumberExpression<BigDecimal> mar = moduleTarget.amountMar.sum();
        NumberExpression<BigDecimal> apr = moduleTarget.amountApr.sum();
        NumberExpression<BigDecimal> may = moduleTarget.amountMay.sum();
        NumberExpression<BigDecimal> jun = moduleTarget.amountJun.sum();
        NumberExpression<BigDecimal> jul = moduleTarget.amountJul.sum();
        NumberExpression<BigDecimal> aug = moduleTarget.amountAug.sum();
        NumberExpression<BigDecimal> sep = moduleTarget.amountSep.sum();
        NumberExpression<BigDecimal> oct = moduleTarget.amountOct.sum();
        NumberExpression<BigDecimal> nov = moduleTarget.amountNov.sum();
        NumberExpression<BigDecimal> dec = moduleTarget.amountDec.sum();
        List<Tuple> rows = queryFactory
                .select(
                        moduleTarget.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .from(moduleTarget)
                .join(nodeModule).on(nodeModule.id.eq(moduleTarget.nodeModuleId))
                .where(
                        moduleTarget.nodeBusinessId.eq(businessId),
                        moduleTarget.year.eq(year),
                        moduleTarget.isActive.isTrue(),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse())
                .groupBy(moduleTarget.currencyCode)
                .fetch();
        if (rows.isEmpty()) {
            return List.of();
        }
        return rows.stream()
                .map(row -> new CurrencyMonthlyAmountRow(
                        row.get(moduleTarget.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    @Override
    public long countSnapshotMeasures(Long businessId, int year) {
        Long count = queryFactory
                .select(nodeMeasure.id.count())
                .from(nodeMeasure)
                .where(snapshotScope(nodeMeasure, businessId, year))
                .fetchOne();
        return count == null ? 0L : count;
    }

    @Override
    public long countSnapshotMeasuresByOwner(Long businessId, int year, Long ownerId) {
        Long count = queryFactory
                .select(nodeMeasure.id.count())
                .from(nodeMeasure)
                .where(snapshotScope(nodeMeasure, businessId, year), nodeMeasure.measureOwnerId.eq(ownerId))
                .fetchOne();
        return count == null ? 0L : count;
    }

    @Override
    public long countMonthlySubmittedMeasures(Long businessId, int year, int month) {
        Long count = queryFactory
                .select(measureSubmission.nodeMeasureId.countDistinct())
                .from(measureSubmission)
                .join(nodeMeasure).on(nodeMeasure.id.eq(measureSubmission.nodeMeasureId))
                .where(snapshotScope(nodeMeasure, businessId, year), measureSubmission.year.eq(year), measureSubmission.month.eq(month))
                .fetchOne();
        return count == null ? 0L : count;
    }

    @Override
    public List<LevelCountRow> findSnapshotLevelCounts(Long businessId, int year) {
        NumberExpression<Long> countExpr = nodeMeasure.id.count();
        List<Tuple> rows = queryFactory
                .select(nodeMeasure.measureLevelCode, countExpr)
                .from(nodeMeasure)
                .where(snapshotScope(nodeMeasure, businessId, year), nodeMeasure.measureLevelCode.in(DASHBOARD_LEVEL_CODES))
                .groupBy(nodeMeasure.measureLevelCode)
                .fetch();

        return rows.stream()
                .map(row -> new LevelCountRow(row.get(nodeMeasure.measureLevelCode), toLong(row.get(countExpr))))
                .toList();
    }

    @Override
    public List<ModuleCountRow> findSnapshotModuleCounts(Long businessId, int year) {
        NumberExpression<Long> countExpr = nodeMeasure.id.count();
        List<Tuple> rows = baseMeasureToModuleQuery()
                .select(nodeModule.id, nodeModule.name, countExpr)
                .where(snapshotScope(nodeMeasure, businessId, year))
                .groupBy(nodeModule.id, nodeModule.name)
                .fetch();

        return rows.stream()
                .map(row -> new ModuleCountRow(row.get(nodeModule.id), row.get(nodeModule.name), toLong(row.get(countExpr))))
                .toList();
    }

    @Override
    public Map<Long, String> findActiveModuleNames(Long businessId) {
        List<Tuple> rows = queryFactory
                .select(nodeModule.id, nodeModule.name)
                .from(nodeModule)
                .where(
                        nodeModule.nodeBusinessId.eq(businessId),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse())
                .fetch();

        Map<Long, String> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeModule.id), row.get(nodeModule.name));
        }
        return result;
    }

    @Override
    public List<MomHistoryEventRow> findMomHistoryEvents(Long businessId, int year, LocalDateTime from, LocalDateTime to) {
        List<Tuple> rows = queryFactory
                .select(
                        nodeMeasureHistory.id,
                        nodeMeasureHistory.nodeMeasureId,
                        nodeMeasureHistory.measureChangeTypeCode,
                        nodeMeasureHistory.measureLevelCode,
                        nodeMeasureHistory.fromNodeModuleId,
                        nodeMeasureHistory.toNodeModuleId,
                        nodeMeasureHistory.isChangedMeasureLevelCode,
                        nodeMeasureHistory.isChangedNodeModuleId,
                        nodeMeasureHistory.isChangedMeasureStatusCode,
                        nodeMeasureHistory.measureStatusCode,
                        nodeMeasureHistory.regDtm)
                .from(nodeMeasureHistory)
                .join(nodeMeasure).on(nodeMeasure.id.eq(nodeMeasureHistory.nodeMeasureId))
                .where(momPopulationScope(nodeMeasure, businessId, year), nodeMeasureHistory.regDtm.goe(from), nodeMeasureHistory.regDtm.lt(to))
                .orderBy(nodeMeasureHistory.regDtm.asc(), nodeMeasureHistory.id.asc())
                .fetch();

        return rows.stream()
                .map(row -> new MomHistoryEventRow(
                        row.get(nodeMeasureHistory.id),
                        row.get(nodeMeasureHistory.nodeMeasureId),
                        row.get(nodeMeasureHistory.measureChangeTypeCode),
                        row.get(nodeMeasureHistory.measureLevelCode),
                        row.get(nodeMeasureHistory.fromNodeModuleId),
                        row.get(nodeMeasureHistory.toNodeModuleId),
                        row.get(nodeMeasureHistory.isChangedMeasureLevelCode),
                        row.get(nodeMeasureHistory.isChangedNodeModuleId),
                        row.get(nodeMeasureHistory.isChangedMeasureStatusCode),
                        row.get(nodeMeasureHistory.measureStatusCode),
                        row.get(nodeMeasureHistory.regDtm)))
                .toList();
    }

    @Override
    public Map<Long, String> findLatestLevelBefore(Long businessId, int year, LocalDateTime before, List<Long> measureIds) {
        if (measureIds == null || measureIds.isEmpty()) {
            return Map.of();
        }

        com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasureHistory h2 =
                new com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasureHistory("h2");
        com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure n2 =
                new com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure("n2");

        List<Tuple> rows = queryFactory
                .select(nodeMeasureHistory.nodeMeasureId, nodeMeasureHistory.measureLevelCode)
                .from(nodeMeasureHistory)
                .where(nodeMeasureHistory.id.in(
                        JPAExpressions.select(h2.id.max())
                                .from(h2)
                                .join(n2).on(n2.id.eq(h2.nodeMeasureId))
                                .where(h2.nodeMeasureId.in(measureIds), momPopulationScope(n2, businessId, year), h2.regDtm.lt(before))
                                .groupBy(h2.nodeMeasureId)))
                .fetch();

        Map<Long, String> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeMeasureHistory.nodeMeasureId), row.get(nodeMeasureHistory.measureLevelCode));
        }
        return result;
    }

    @Override
    public Map<Long, Long> findModuleIdsByMeasureIds(List<Long> measureIds) {
        if (measureIds == null || measureIds.isEmpty()) {
            return Map.of();
        }

        List<Tuple> rows = baseMeasureToModuleQuery()
                .select(nodeMeasure.id, nodeModule.id)
                .where(nodeMeasure.id.in(measureIds))
                .fetch();

        Map<Long, Long> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeMeasure.id), row.get(nodeModule.id));
        }
        return result;
    }

    private BooleanExpression snapshotScope(
            com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure measure,
            Long businessId,
            int year) {
        return measure.nodeBusinessId.eq(businessId)
                .and(measure.startYear.isNotNull())
                .and(measure.endYear.isNotNull())
                .and(measure.startYear.loe(year))
                .and(measure.endYear.goe(year))
                .and(measure.nodeInitiative.isNotNull())
                .and(measure.nodeInitiative.isTmp.isFalse())
                .and(measure.measureStatusCode.notIn(SNAPSHOT_EXCLUDED_STATUS))
                .and(measure.isActive.isTrue());
    }

    private BooleanExpression momPopulationScope(
            com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure measure,
            Long businessId,
            int year) {
        return measure.nodeBusinessId.eq(businessId)
                .and(measure.startYear.isNotNull())
                .and(measure.endYear.isNotNull())
                .and(measure.startYear.loe(year))
                .and(measure.endYear.goe(year))
                .and(measure.nodeInitiative.isNotNull())
                .and(measure.nodeInitiative.isTmp.isFalse());
    }

    private com.querydsl.jpa.impl.JPAQuery<?> baseMeasureToModuleQuery() {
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
