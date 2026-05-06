package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureLog.measureLog;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialPlan.measurePotentialPlan;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureTask.measureTask;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardHighRiskMeasuresQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureTask;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.DateTimeExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DashboardHighRiskMeasuresQueryAdapter implements DashboardHighRiskMeasuresQueryPort {

    private static final List<String> IDLE_LOG_TARGETS = List.of(
            ComMeasureLogTargetCode.MEASURE.getCode(),
            ComMeasureLogTargetCode.TASK.getCode(),
            ComMeasureLogTargetCode.POTENTIAL.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public List<IdleRow> findIdleTopMeasures(Long businessId, int year, int size) {
        DateTimeExpression<java.time.LocalDateTime> lastUpdate = measureLog.regDtm.max();
        return baseMeasureToModuleQuery()
                .join(measureLog).on(
                        measureLog.nodeMeasureId.eq(nodeMeasure.id),
                        measureLog.measureLogTargetCode.in(IDLE_LOG_TARGETS))
                .select(Projections.constructor(
                        IdleRow.class,
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeMeasure.name,
                        nodeMeasure.measureLevelCode,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.isSecure,
                        lastUpdate))
                .where(snapshotScope(businessId, year))
                .groupBy(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeMeasure.name,
                        nodeMeasure.measureLevelCode,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.isSecure)
                .orderBy(lastUpdate.asc(), nodeMeasure.id.asc())
                .limit(size)
                .fetch();
    }

    @Override
    public List<ShortfallMonthlyRawRow> findShortfallPlanMonthlyByMeasure(Long businessId, int year) {
        return findShortfallMonthlyByMeasure(businessId, year, ShortfallSource.PLAN);
    }

    @Override
    public List<ShortfallMonthlyRawRow> findShortfallPotentialMonthlyByMeasure(Long businessId, int year) {
        return findShortfallMonthlyByMeasure(businessId, year, ShortfallSource.POTENTIAL);
    }

    @Override
    public List<OverdueRow> findOverdueTopMeasures(Long businessId, int year, int size) {
        QMeasureTask measureTaskSub = new QMeasureTask("measureTaskSub");

        // 1차: task 정보만으로 top N 추출 (Started + 최신 task + diff > 0)
        List<OverdueTopRow> topRows = queryFactory
                .from(nodeMeasure)
                .join(measureTask).on(measureTask.nodeMeasureId.eq(nodeMeasure.id))
                .select(Projections.constructor(
                        OverdueTopRow.class,
                        nodeMeasure.id,
                        measureTask.planEndDate,
                        measureTask.endDate,
                        measureTask.diffEndDay))
                .where(
                        snapshotScope(businessId, year),
                        measureTask.isActive.isTrue(),
                        measureTask.taskStatusCode.eq(ComTaskStatusCode.STARTED.getCode()),
                        measureTask.diffEndDay.gt(0),
                        JPAExpressions
                                .selectOne()
                                .from(measureTaskSub)
                                .where(
                                        measureTaskSub.nodeMeasureId.eq(nodeMeasure.id),
                                        measureTaskSub.isActive.isTrue(),
                                        measureTaskSub.taskStatusCode.eq(ComTaskStatusCode.STARTED.getCode()),
                                        measureTaskSub.regDtm.gt(measureTask.regDtm)
                                                .or(measureTaskSub.regDtm.eq(measureTask.regDtm)
                                                        .and(measureTaskSub.id.gt(measureTask.id))))
                                .notExists())
                .orderBy(measureTask.diffEndDay.desc(), nodeMeasure.id.asc())
                .limit(size)
                .fetch();

        if (topRows.isEmpty()) {
            return List.of();
        }

        List<Long> measureIds = new ArrayList<>(topRows.size());
        Map<Long, OverdueTopRow> topByMeasure = new LinkedHashMap<>();
        for (OverdueTopRow row : topRows) {
            Long measureId = row.nodeMeasureId();
            measureIds.add(measureId);
            topByMeasure.put(measureId, row);
        }

        // 2차: top N measure의 표시용 상세정보 조회
        List<OverdueDetailRow> details = baseMeasureToModuleQuery()
                .select(Projections.constructor(
                        OverdueDetailRow.class,
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeMeasure.name,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.isSecure))
                .where(nodeMeasure.id.in(measureIds))
                .fetch();

        Map<Long, OverdueDetailRow> detailByMeasure = new HashMap<>();
        for (OverdueDetailRow row : details) {
            detailByMeasure.put(row.nodeMeasureId(), row);
        }

        List<OverdueRow> result = new ArrayList<>(measureIds.size());
        for (Long measureId : measureIds) {
            OverdueDetailRow detail = detailByMeasure.get(measureId);
            if (detail == null) {
                continue;
            }
            OverdueTopRow top = topByMeasure.get(measureId);
            result.add(new OverdueRow(
                    measureId,
                    detail.trackingId(),
                    detail.moduleName(),
                    detail.measureName(),
                    detail.ownerId(),
                    detail.isSecure(),
                    top.planEndDate(),
                    top.endDate(),
                    top.diffEndDay()));
        }
        return result;
    }

    private List<ShortfallMonthlyRawRow> findShortfallMonthlyByMeasure(
            Long businessId,
            int year,
            ShortfallSource source) {
        NumberExpression<BigDecimal> sumJan;
        NumberExpression<BigDecimal> sumFeb;
        NumberExpression<BigDecimal> sumMar;
        NumberExpression<BigDecimal> sumApr;
        NumberExpression<BigDecimal> sumMay;
        NumberExpression<BigDecimal> sumJun;
        NumberExpression<BigDecimal> sumJul;
        NumberExpression<BigDecimal> sumAug;
        NumberExpression<BigDecimal> sumSep;
        NumberExpression<BigDecimal> sumOct;
        NumberExpression<BigDecimal> sumNov;
        NumberExpression<BigDecimal> sumDec;

        var query = baseMeasureToModuleQuery();

        if (source == ShortfallSource.PLAN) {
            sumJan = measurePotentialPlanDetail.amountJan.sum();
            sumFeb = measurePotentialPlanDetail.amountFeb.sum();
            sumMar = measurePotentialPlanDetail.amountMar.sum();
            sumApr = measurePotentialPlanDetail.amountApr.sum();
            sumMay = measurePotentialPlanDetail.amountMay.sum();
            sumJun = measurePotentialPlanDetail.amountJun.sum();
            sumJul = measurePotentialPlanDetail.amountJul.sum();
            sumAug = measurePotentialPlanDetail.amountAug.sum();
            sumSep = measurePotentialPlanDetail.amountSep.sum();
            sumOct = measurePotentialPlanDetail.amountOct.sum();
            sumNov = measurePotentialPlanDetail.amountNov.sum();
            sumDec = measurePotentialPlanDetail.amountDec.sum();

            query = query
                    .join(measurePotentialPlan).on(
                            measurePotentialPlan.nodeMeasureId.eq(nodeMeasure.id),
                            measurePotentialPlan.isActive.isTrue(),
                            excludeAnnualForecastSnapshotPotentialPlanAccounts())
                    .join(measurePotentialPlanDetail).on(
                            measurePotentialPlanDetail.measurePotentialPlanId.eq(measurePotentialPlan.id),
                            measurePotentialPlanDetail.year.eq(year));
        } else {
            sumJan = measurePotentialDetail.amountJan.sum();
            sumFeb = measurePotentialDetail.amountFeb.sum();
            sumMar = measurePotentialDetail.amountMar.sum();
            sumApr = measurePotentialDetail.amountApr.sum();
            sumMay = measurePotentialDetail.amountMay.sum();
            sumJun = measurePotentialDetail.amountJun.sum();
            sumJul = measurePotentialDetail.amountJul.sum();
            sumAug = measurePotentialDetail.amountAug.sum();
            sumSep = measurePotentialDetail.amountSep.sum();
            sumOct = measurePotentialDetail.amountOct.sum();
            sumNov = measurePotentialDetail.amountNov.sum();
            sumDec = measurePotentialDetail.amountDec.sum();

            query = query
                    .join(measurePotential).on(
                            measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                            measurePotential.isActive.isTrue(),
                            excludeAnnualForecastSnapshotPotentialAccounts())
                    .join(measurePotentialDetail).on(
                            measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                            measurePotentialDetail.year.eq(year));
        }

        List<Tuple> rows = query
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeMeasure.name,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.isSecure,
                        nodeMeasure.currencyCode,
                        sumJan, sumFeb, sumMar, sumApr, sumMay, sumJun,
                        sumJul, sumAug, sumSep, sumOct, sumNov, sumDec)
                .where(
                        snapshotScope(businessId, year),
                        nodeMeasure.measureLevelCode.goe("02"))
                .groupBy(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeMeasure.name,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.isSecure,
                        nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> toShortfallMonthlyRawRow(
                        row,
                        sumJan, sumFeb, sumMar, sumApr, sumMay, sumJun,
                        sumJul, sumAug, sumSep, sumOct, sumNov, sumDec))
                .toList();
    }

    private ShortfallMonthlyRawRow toShortfallMonthlyRawRow(
            Tuple row,
            NumberExpression<BigDecimal> sumJan,
            NumberExpression<BigDecimal> sumFeb,
            NumberExpression<BigDecimal> sumMar,
            NumberExpression<BigDecimal> sumApr,
            NumberExpression<BigDecimal> sumMay,
            NumberExpression<BigDecimal> sumJun,
            NumberExpression<BigDecimal> sumJul,
            NumberExpression<BigDecimal> sumAug,
            NumberExpression<BigDecimal> sumSep,
            NumberExpression<BigDecimal> sumOct,
            NumberExpression<BigDecimal> sumNov,
            NumberExpression<BigDecimal> sumDec) {
        return new ShortfallMonthlyRawRow(
                row.get(nodeMeasure.id),
                row.get(nodeMeasure.trackingId),
                row.get(nodeModule.name),
                row.get(nodeMeasure.name),
                row.get(nodeMeasure.measureOwnerId),
                row.get(nodeMeasure.isSecure),
                row.get(nodeMeasure.currencyCode),
                nz(row.get(sumJan)),
                nz(row.get(sumFeb)),
                nz(row.get(sumMar)),
                nz(row.get(sumApr)),
                nz(row.get(sumMay)),
                nz(row.get(sumJun)),
                nz(row.get(sumJul)),
                nz(row.get(sumAug)),
                nz(row.get(sumSep)),
                nz(row.get(sumOct)),
                nz(row.get(sumNov)),
                nz(row.get(sumDec)));
    }

    private BooleanExpression snapshotScope(Long businessId, int year) {
        return nodeMeasure.nodeBusinessId.eq(businessId)
                .and(nodeMeasure.startYear.isNotNull())
                .and(nodeMeasure.endYear.isNotNull())
                .and(nodeMeasure.startYear.loe(year))
                .and(nodeMeasure.endYear.goe(year))
                .and(nodeInitiative.isTmp.isFalse())
                .and(nodeMeasure.measureStatusCode.eq(ComMeasureStatusCode.START.getCode()))
                .and(nodeMeasure.isActive.isTrue());
    }

    private JPAQuery<?> baseMeasureToModuleQuery() {
        return queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId.coalesce(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
    }

    private BooleanExpression excludeAnnualForecastSnapshotPotentialAccounts() {
        return measurePotential.measureAccountCode.isNull()
                .or(measurePotential.measureAccountCode.notIn(
                        MeasureAccountExcludedFromManagement.ANNUAL_FORECAST_EXCLUDED_POTENTIAL_ACCOUNT_CODES));
    }

    private BooleanExpression excludeAnnualForecastSnapshotPotentialPlanAccounts() {
        return measurePotentialPlan.measureAccountCode.isNull()
                .or(measurePotentialPlan.measureAccountCode.notIn(
                        MeasureAccountExcludedFromManagement.ANNUAL_FORECAST_EXCLUDED_POTENTIAL_ACCOUNT_CODES));
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public record OverdueTopRow(
            Long nodeMeasureId,
            LocalDate planEndDate,
            LocalDate endDate,
            Integer diffEndDay) { }

    public record OverdueDetailRow(
            Long nodeMeasureId,
            String trackingId,
            String moduleName,
            String measureName,
            Long ownerId,
            Boolean isSecure) { }

    private enum ShortfallSource {
        PLAN,
        POTENTIAL
    }
}
