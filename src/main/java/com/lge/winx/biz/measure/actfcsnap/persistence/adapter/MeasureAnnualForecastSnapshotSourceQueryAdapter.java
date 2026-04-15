package com.lge.winx.biz.measure.actfcsnap.persistence.adapter;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAnnualForecastSnapshotSourceQueryAdapter implements MeasureAnnualForecastSnapshotSourceQueryPort {

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.Ready.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public List<SnapshotSourceRow> findSnapshotSourceRows(Long businessId, int captureYear) {
        List<Tuple> candidates = fetchMeasureCandidates(businessId, captureYear);
        Map<Long, BigDecimal[]> potentialSumsByMeasureId = fetchPotentialMonthlySumsByMeasureId(businessId, captureYear);

        return candidates.stream()
                .map(row -> toSnapshotSourceRow(row, potentialSumsByMeasureId))
                .toList();
    }

    private List<Tuple> fetchMeasureCandidates(Long businessId, int captureYear) {
        return baseMeasureQuery()
                .select(
                        nodeMeasure.nodeBusinessId,
                        nodeModule.id,
                        nodeWorkstream.id,
                        nodeProject.id,
                        nodeInitiative.id,
                        nodeMeasure.id,
                        nodeMeasure.measureStatusCode,
                        nodeMeasure.measureLevelCode,
                        nodeMeasure.currencyCode)
                .where(snapshotScope(businessId, captureYear))
                .fetch();
    }

    private Map<Long, BigDecimal[]> fetchPotentialMonthlySumsByMeasureId(Long businessId, int captureYear) {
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

        // IL2+만 집계. Potential·Detail은 LEFT JOIN → 없으면 SUM NULL(nz로 0). 계정 제외는 WHERE가 아니라 mp JOIN ON에 둔다
        // (제외 계정만 있어도 measure 행이 사라지지 않음).
        List<Tuple> rows = queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .leftJoin(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(captureYear))
                .where(snapshotScopeIl2Plus(businessId, captureYear))
                .groupBy(nodeMeasure.id)
                .select(nodeMeasure.id, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .fetch();

        Map<Long, BigDecimal[]> map = new HashMap<>();
        for (Tuple t : rows) {
            Long measureId = t.get(nodeMeasure.id);
            map.put(
                    measureId,
                    new BigDecimal[] {
                        nz(t.get(jan)),
                        nz(t.get(feb)),
                        nz(t.get(mar)),
                        nz(t.get(apr)),
                        nz(t.get(may)),
                        nz(t.get(jun)),
                        nz(t.get(jul)),
                        nz(t.get(aug)),
                        nz(t.get(sep)),
                        nz(t.get(oct)),
                        nz(t.get(nov)),
                        nz(t.get(dec))
                    });
        }
        return map;
    }

    private SnapshotSourceRow toSnapshotSourceRow(Tuple row, Map<Long, BigDecimal[]> potentialSumsByMeasureId) {
        Long measureId = row.get(nodeMeasure.id);
        String levelCode = row.get(nodeMeasure.measureLevelCode);

        if (MeasureLevelCode.isIl0OrIl1(levelCode)) {
            return new SnapshotSourceRow(
                    row.get(nodeMeasure.nodeBusinessId),
                    row.get(nodeModule.id),
                    row.get(nodeWorkstream.id),
                    row.get(nodeProject.id),
                    row.get(nodeInitiative.id),
                    measureId,
                    row.get(nodeMeasure.measureStatusCode),
                    levelCode,
                    row.get(nodeMeasure.currencyCode),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null);
        }

        BigDecimal[] m = potentialSumsByMeasureId.getOrDefault(measureId, ZERO_MONTHS);
        return new SnapshotSourceRow(
                row.get(nodeMeasure.nodeBusinessId),
                row.get(nodeModule.id),
                row.get(nodeWorkstream.id),
                row.get(nodeProject.id),
                row.get(nodeInitiative.id),
                measureId,
                row.get(nodeMeasure.measureStatusCode),
                levelCode,
                row.get(nodeMeasure.currencyCode),
                m[0],
                m[1],
                m[2],
                m[3],
                m[4],
                m[5],
                m[6],
                m[7],
                m[8],
                m[9],
                m[10],
                m[11]);
    }

    private static final BigDecimal[] ZERO_MONTHS = {
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
    };

    /**
     * {@link com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential#getMeasureAccountCode()
     * measure_potential.measure_account_code} 기준으로 집계에 포함할 Potential만 JOIN한다 (LEFT JOIN ON).
     */
    private BooleanExpression excludeAnnualForecastSnapshotPotentialAccounts() {
        return measurePotential.measureAccountCode.isNull()
                .or(measurePotential.measureAccountCode.notIn(
                        MeasureAccountExcludedFromManagement.ANNUAL_FORECAST_SNAPSHOT_EXCLUDED_POTENTIAL_ACCOUNT_CODES));
    }

    /** DB에는 {@code measure_level_code}가 02~04(공통코드)로만 저장된다. */
    private BooleanExpression measureLevelIl2OrHigher() {
        return nodeMeasure.measureLevelCode.in(
                MeasureLevelCode.IL2.getCode(),
                MeasureLevelCode.IL3.getCode(),
                MeasureLevelCode.IL4.getCode());
    }

    private BooleanExpression snapshotScopeIl2Plus(Long businessId, int captureYear) {
        return snapshotScope(businessId, captureYear).and(measureLevelIl2OrHigher());
    }

    private BooleanExpression snapshotScope(Long businessId, int captureYear) {
        return nodeMeasure.nodeBusinessId.eq(businessId)
                .and(nodeMeasure.startYear.isNotNull())
                .and(nodeMeasure.endYear.isNotNull())
                .and(nodeMeasure.startYear.loe(captureYear))
                .and(nodeMeasure.endYear.goe(captureYear))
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

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
