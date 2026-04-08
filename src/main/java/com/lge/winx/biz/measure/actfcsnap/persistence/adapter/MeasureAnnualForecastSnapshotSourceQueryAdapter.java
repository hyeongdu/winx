package com.lge.winx.biz.measure.actfcsnap.persistence.adapter;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAnnualForecastSnapshotSourceQueryAdapter implements MeasureAnnualForecastSnapshotSourceQueryPort {

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public List<SnapshotSourceRow> findSnapshotSourceRows(Long businessId, int targetYear) {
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

        List<Tuple> rows = baseMeasureQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue())
                .join(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(targetYear))
                .select(
                        nodeMeasure.nodeBusinessId,
                        nodeModule.id,
                        nodeWorkstream.id,
                        nodeProject.id,
                        nodeInitiative.id,
                        nodeMeasure.id,
                        nodeMeasure.measureLevelCode,
                        nodeMeasure.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(snapshotScope(businessId, targetYear))
                .groupBy(
                        nodeMeasure.nodeBusinessId,
                        nodeModule.id,
                        nodeWorkstream.id,
                        nodeProject.id,
                        nodeInitiative.id,
                        nodeMeasure.id,
                        nodeMeasure.measureLevelCode,
                        nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new SnapshotSourceRow(
                        row.get(nodeMeasure.nodeBusinessId),
                        row.get(nodeModule.id),
                        row.get(nodeWorkstream.id),
                        row.get(nodeProject.id),
                        row.get(nodeInitiative.id),
                        row.get(nodeMeasure.id),
                        row.get(nodeMeasure.measureLevelCode),
                        row.get(nodeMeasure.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    private BooleanExpression snapshotScope(Long businessId, int targetYear) {
        return nodeMeasure.nodeBusinessId.eq(businessId)
                .and(nodeMeasure.startYear.isNotNull())
                .and(nodeMeasure.endYear.isNotNull())
                .and(nodeMeasure.startYear.loe(targetYear))
                .and(nodeMeasure.endYear.goe(targetYear))
                .and(nodeInitiative.isTmp.isFalse())
                .and(nodeMeasure.measureStatusCode.notIn(SNAPSHOT_EXCLUDED_STATUS))
                .and(nodeMeasure.isActive.isTrue());
    }

    private JPAQuery<?> baseMeasureQuery() {
        return queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId.coalesce(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
