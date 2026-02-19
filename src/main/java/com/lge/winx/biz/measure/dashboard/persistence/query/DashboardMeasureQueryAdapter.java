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

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.COMPLETED.getCode(),
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());
    private static final List<String> DASHBOARD_LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public BigDecimal sumSnapshotPotential(Long businessId, int year) {
        BigDecimal value = queryFactory
                .select(measurePotentialDetail.totalAmount.sum())
                .from(nodeMeasure)
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .where(
                        snapshotScope(nodeMeasure, businessId, year),
                        measurePotential.isActive.isTrue(),
                        measurePotentialDetail.year.eq(year))
                .fetchOne();
        return zeroIfNull(value);
    }

    @Override
    public BigDecimal sumSnapshotPotentialByOwner(Long businessId, int year, Long ownerId) {
        BigDecimal value = queryFactory
                .select(measurePotentialDetail.totalAmount.sum())
                .from(nodeMeasure)
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .where(
                        snapshotScope(nodeMeasure, businessId, year),
                        nodeMeasure.measureOwnerId.eq(ownerId),
                        measurePotential.isActive.isTrue(),
                        measurePotentialDetail.year.eq(year))
                .fetchOne();
        return zeroIfNull(value);
    }

    @Override
    public BigDecimal sumModuleTarget(Long businessId, int year) {
        QModuleTarget moduleTarget = QModuleTarget.moduleTarget;
        BigDecimal value = queryFactory
                .select(moduleTarget.totalAmount.sum())
                .from(moduleTarget)
                .where(
                        moduleTarget.nodeBusinessId.eq(businessId),
                        moduleTarget.year.eq(year),
                        moduleTarget.isActive.isTrue())
                .fetchOne();
        return zeroIfNull(value);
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
                .where(
                        snapshotScope(nodeMeasure, businessId, year),
                        nodeMeasure.measureOwnerId.eq(ownerId))
                .fetchOne();
        return count == null ? 0L : count;
    }

    @Override
    public long countMonthlySubmittedMeasures(Long businessId, int year, int month) {
        Long count = queryFactory
                .select(measureSubmission.nodeMeasureId.countDistinct())
                .from(measureSubmission)
                .join(nodeMeasure).on(nodeMeasure.id.eq(measureSubmission.nodeMeasureId))
                .where(
                        snapshotScope(nodeMeasure, businessId, year),
                        measureSubmission.year.eq(year),
                        measureSubmission.month.eq(month))
                .fetchOne();
        return count == null ? 0L : count;
    }

    @Override
    public List<LevelCountRow> findSnapshotLevelCounts(Long businessId, int year) {
        NumberExpression<Long> countExpr = nodeMeasure.id.count();
        List<Tuple> rows = queryFactory
                .select(nodeMeasure.measureLevelCode, countExpr)
                .from(nodeMeasure)
                .where(
                        snapshotScope(nodeMeasure, businessId, year),
                        nodeMeasure.measureLevelCode.in(DASHBOARD_LEVEL_CODES))
                .groupBy(nodeMeasure.measureLevelCode)
                .fetch();

        return rows.stream()
                .map(row -> new LevelCountRow(
                        row.get(nodeMeasure.measureLevelCode),
                        toLong(row.get(countExpr))))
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
                .map(row -> new ModuleCountRow(
                        row.get(nodeModule.id),
                        row.get(nodeModule.name),
                        toLong(row.get(countExpr))))
                .toList();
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
                .where(
                        momPopulationScope(nodeMeasure, businessId, year),
                        nodeMeasureHistory.regDtm.goe(from),
                        nodeMeasureHistory.regDtm.lt(to))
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
    public Map<Long, String> findLatestLevelBefore(
            Long businessId, int year, LocalDateTime before, List<Long> measureIds) {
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
                                .where(
                                        h2.nodeMeasureId.in(measureIds),
                                        momPopulationScope(n2, businessId, year),
                                        h2.regDtm.lt(before))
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

    @Override
    public Map<Long, String> findModuleNamesByIds(List<Long> moduleIds) {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return Map.of();
        }

        List<Tuple> rows = queryFactory
                .select(nodeModule.id, nodeModule.name)
                .from(nodeModule)
                .where(nodeModule.id.in(moduleIds))
                .fetch();

        Map<Long, String> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeModule.id), row.get(nodeModule.name));
        }
        return result;
    }

    /**
     * Snapshot 스코프:
     * business + year 범위 + status 제외 + isActive=true.
     */
    private BooleanExpression snapshotScope(
            com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure measure,
            Long businessId,
            int year) {
        return measure.nodeBusinessId.eq(businessId)
                .and(measure.startYear.isNotNull())
                .and(measure.endYear.isNotNull())
                .and(measure.startYear.loe(year))
                .and(measure.endYear.goe(year))
                .and(measure.measureStatusCode.notIn(SNAPSHOT_EXCLUDED_STATUS))
                .and(measure.isActive.isTrue());
    }

    /**
     * MoM 모수 스코프:
     * business + year 범위만 적용 (status/isActive 필터 미적용).
     */
    private BooleanExpression momPopulationScope(
            com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure measure,
            Long businessId,
            int year) {
        return measure.nodeBusinessId.eq(businessId)
                .and(measure.startYear.isNotNull())
                .and(measure.endYear.isNotNull())
                .and(measure.startYear.loe(year))
                .and(measure.endYear.goe(year));
    }

    /**
     * measure -> initiative/project/workstream/module 조인을 공통화한다.
     */
    private com.querydsl.jpa.impl.JPAQuery<?> baseMeasureToModuleQuery() {
        return queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private long toLong(Number value) {
        return value == null ? 0L : value.longValue();
    }
}
