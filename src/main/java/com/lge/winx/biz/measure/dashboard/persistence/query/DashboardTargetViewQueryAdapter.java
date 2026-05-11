package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardTargetViewQueryPort;
import com.lge.winx.biz.moduletarget.persistence.entity.QModuleTarget;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DashboardTargetViewQueryAdapter implements DashboardTargetViewQueryPort {

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());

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
                .fetch();

        Map<Long, String> result = new LinkedHashMap<>();
        for (Tuple row : rows) {
            result.put(row.get(nodeModule.id), row.get(nodeModule.name));
        }
        return result;
    }

    @Override
    public List<ModuleMonthlyTargetRow> findModuleMonthlyTargets(Long businessId, int year) {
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
                .select(moduleTarget.nodeModuleId, moduleTarget.currencyCode, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .from(moduleTarget)
                .join(nodeModule).on(nodeModule.id.eq(moduleTarget.nodeModuleId))
                .where(
                        moduleTarget.nodeBusinessId.eq(businessId),
                        moduleTarget.year.eq(year),
                        moduleTarget.isActive.isTrue(),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse())
                .groupBy(moduleTarget.nodeModuleId, moduleTarget.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new ModuleMonthlyTargetRow(
                        row.get(moduleTarget.nodeModuleId),
                        row.get(moduleTarget.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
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
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(
                        nodeModule.id,
                        nodeModule.name,
                        nodeMeasure.currencyCode,
                        sumJan, sumFeb, sumMar, sumApr, sumMay, sumJun,
                        sumJul, sumAug, sumSep, sumOct, sumNov, sumDec)
                .where(
                        snapshotScope(businessId, year),
                        nodeModule.id.isNotNull(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeModule.id, nodeModule.name, nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new ModuleMonthlyPotentialRow(
                        row.get(nodeModule.id),
                        row.get(nodeModule.name),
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
                        nz(row.get(sumDec))))
                .toList();
    }

    @Override
    public MeasureListSlice findTargetViewMeasureSlice(
            Long businessId,
            int year,
            Long moduleId,
            int fromMonth,
            int toMonth,
            String cursor,
            int size) {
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
        NumberExpression<BigDecimal> periodPotential = periodPotentialExpression(fromMonth, toMonth);

        List<Tuple> contentRows = baseMeasureToModuleQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeMeasure.name,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.isSecure,
                        nodeMeasure.measureStatusCode,
                        nodeMeasure.currencyCode,
                        sumJan, sumFeb, sumMar, sumApr, sumMay, sumJun,
                        sumJul, sumAug, sumSep, sumOct, sumNov, sumDec)
                .where(
                        snapshotScope(businessId, year),
                        moduleId != null ? nodeModule.id.eq(moduleId) : null,
                        cursor != null ? nodeMeasure.trackingId.gt(cursor) : null,
                        measurePotentialDetail.year.eq(year))
                .groupBy(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeMeasure.name,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.measureStatusCode,
                        nodeMeasure.currencyCode)
                .having(periodPotential.ne(BigDecimal.ZERO))
                .orderBy(nodeMeasure.trackingId.asc())
                .limit(size + 1L)
                .fetch();

        boolean hasNext = contentRows.size() > size;
        List<Tuple> slicedRows = hasNext ? contentRows.subList(0, size) : contentRows;
        List<MeasureListItemRow> rows = slicedRows.stream()
                .map(row -> new MeasureListItemRow(
                        row.get(nodeMeasure.id),
                        row.get(nodeMeasure.trackingId),
                        row.get(nodeMeasure.name),
                        row.get(nodeMeasure.measureOwnerId),
                        row.get(nodeMeasure.isSecure),
                        row.get(nodeMeasure.measureStatusCode),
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
                        nz(row.get(sumDec))))
                .toList();

        String nextCursor = hasNext && !rows.isEmpty() ? rows.get(rows.size() - 1).getTrackingId() : null;
        return new MeasureListSlice(hasNext, nextCursor, new ArrayList<>(rows));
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

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private NumberExpression<BigDecimal> periodPotentialExpression(int fromMonth, int toMonth) {
        List<NumberExpression<BigDecimal>> monthly = List.of(
                measurePotentialDetail.amountJan.sum(),
                measurePotentialDetail.amountFeb.sum(),
                measurePotentialDetail.amountMar.sum(),
                measurePotentialDetail.amountApr.sum(),
                measurePotentialDetail.amountMay.sum(),
                measurePotentialDetail.amountJun.sum(),
                measurePotentialDetail.amountJul.sum(),
                measurePotentialDetail.amountAug.sum(),
                measurePotentialDetail.amountSep.sum(),
                measurePotentialDetail.amountOct.sum(),
                measurePotentialDetail.amountNov.sum(),
                measurePotentialDetail.amountDec.sum());

        NumberExpression<BigDecimal> sum = monthly.get(fromMonth - 1);
        for (int i = fromMonth; i <= toMonth - 1; i++) {
            sum = sum.add(monthly.get(i));
        }
        return sum;
    }

}
