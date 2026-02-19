package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardModuleTrendQueryPort;
import com.lge.winx.biz.moduletarget.persistence.entity.QModuleTarget;
import com.lge.winx.common.enums.ComMeasureStatusCode;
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
public class DashboardModuleTrendQueryAdapter implements DashboardModuleTrendQueryPort {

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.COMPLETED.getCode(),
            ComMeasureStatusCode.DROP.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public Map<Long, String> findActiveModuleNames(Long businessId) {
        List<Tuple> rows = queryFactory
                .select(nodeModule.id, nodeModule.name)
                .from(nodeModule)
                .where(
                        nodeModule.nodeBusinessId.eq(businessId),
                        nodeModule.isActive.isTrue())
                .fetch();

        Map<Long, String> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeModule.id), row.get(nodeModule.name));
        }
        return result;
    }

    @Override
    public Map<Long, BigDecimal> findModuleTargets(Long businessId, int year) {
        QModuleTarget moduleTarget = QModuleTarget.moduleTarget;
        List<Tuple> rows = queryFactory
                .select(moduleTarget.nodeModuleId, moduleTarget.totalAmount.sum())
                .from(moduleTarget)
                .where(
                        moduleTarget.nodeBusinessId.eq(businessId),
                        moduleTarget.year.eq(year),
                        moduleTarget.isActive.isTrue())
                .groupBy(moduleTarget.nodeModuleId)
                .fetch();

        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            BigDecimal value = row.get(moduleTarget.totalAmount.sum());
            result.put(row.get(moduleTarget.nodeModuleId), value == null ? BigDecimal.ZERO : value);
        }
        return result;
    }

    @Override
    public List<ModuleMonthlyPotentialRow> findSnapshotMonthlyPotentialByModule(Long businessId, int year) {
        NumberExpression<BigDecimal> sumJan = measurePotentialDetail.amountJan.sum();
        NumberExpression<BigDecimal> sumFeb = measurePotentialDetail.amountFeb.sum();
        NumberExpression<BigDecimal> sumMar = measurePotentialDetail.amountMar.sum();
        NumberExpression<BigDecimal> sumApr = measurePotentialDetail.amountApr.sum();
        NumberExpression<BigDecimal> sumMay = measurePotentialDetail.amountMay.sum();
        NumberExpression<BigDecimal> sumJun = measurePotentialDetail.amountJun.sum();
        NumberExpression<BigDecimal> sumJul = measurePotentialDetail.amountJul.sum();
        NumberExpression<BigDecimal> sumAug = measurePotentialDetail.amountAug.sum();
        NumberExpression<BigDecimal> sumSep = measurePotentialDetail.amountSep.sum();
        NumberExpression<BigDecimal> sumOct = measurePotentialDetail.amountOct.sum();
        NumberExpression<BigDecimal> sumNov = measurePotentialDetail.amountNov.sum();
        NumberExpression<BigDecimal> sumDec = measurePotentialDetail.amountDec.sum();

        List<Tuple> rows = baseMeasureToModuleQuery()
                .join(measurePotential).on(measurePotential.nodeMeasureId.eq(nodeMeasure.id))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(
                        nodeModule.id,
                        nodeModule.name,
                        sumJan, sumFeb, sumMar, sumApr, sumMay, sumJun,
                        sumJul, sumAug, sumSep, sumOct, sumNov, sumDec)
                .where(
                        snapshotScope(businessId, year),
                        nodeModule.id.isNotNull(),
                        measurePotential.isActive.isTrue(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeModule.id, nodeModule.name)
                .fetch();

        return rows.stream()
                .map(row -> new ModuleMonthlyPotentialRow(
                        row.get(nodeModule.id),
                        row.get(nodeModule.name),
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
                        nz(row.get(sumDec))))
                .toList();
    }

    /**
     * Snapshot 스코프:
     * business + year 범위 + status 제외 + isActive=true.
     */
    private BooleanExpression snapshotScope(Long businessId, int year) {
        return nodeMeasure.nodeBusinessId.eq(businessId)
                .and(nodeMeasure.startYear.isNotNull())
                .and(nodeMeasure.endYear.isNotNull())
                .and(nodeMeasure.startYear.loe(year))
                .and(nodeMeasure.endYear.goe(year))
                .and(nodeMeasure.measureStatusCode.notIn(SNAPSHOT_EXCLUDED_STATUS))
                .and(nodeMeasure.isActive.isTrue());
    }

    /**
     * measure -> initiative/project/workstream/module 조인을 공통화한다.
     */
    private JPAQuery<?> baseMeasureToModuleQuery() {
        return queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
