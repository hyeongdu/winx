package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureAnnualForecast.measureAnnualForecast;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewV2QueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.core.types.dsl.NumberPath;
import com.querydsl.core.types.dsl.StringPath;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DashboardProgressViewV2QueryAdapter implements DashboardProgressViewV2QueryPort {

    private static final List<String> SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());
    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());
    private static final List<String> SNAPSHOT_LEVEL_CODES = List.of(
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());

    private final JPAQueryFactory queryFactory;

    @Override
    public long findSnapshotTotals(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<Long> countExpr = nodeMeasure.id.countDistinct();
        Long count = baseMeasureQuery()
                .select(countExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(effectiveFilter))
                .fetchOne();
        return toLong(count);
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

        List<Tuple> rows = baseMeasureQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeMeasure.currencyCode, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(effectiveFilter),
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
    public List<DimensionAggregateRow> findDimensionAggregates(
            Long businessId, int year, EffectiveFilter filter, DimensionType dimension) {
        NumberExpression<Long> countExpr = nodeMeasure.id.countDistinct();
        NumberExpression<BigDecimal> potentialExpr = measurePotentialDetail.totalAmount.sum();

        if (dimension == DimensionType.PROJECT) {
            return findWorkstreamDimensionAggregates(businessId, year, filter, countExpr, potentialExpr);
        }

        NumberPath<Long> idExpr = dimensionIdExpr(dimension);
        StringPath nameExpr = dimensionNameExpr(dimension);
        String typeLabel = dimension.name().toLowerCase();

        List<Tuple> rows = baseMeasureQuery()
                .leftJoin(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .leftJoin(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(year))
                .select(idExpr, nameExpr, countExpr, potentialExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(filter), idExpr.isNotNull())
                .groupBy(idExpr, nameExpr)
                .fetch();

        return rows.stream()
                .map(row -> new DimensionAggregateRow(
                        row.get(idExpr),
                        row.get(nameExpr),
                        typeLabel, // ✅
                        toLong(row.get(countExpr)),
                        nz(row.get(potentialExpr))))
                .toList();
    }

    // ✅ workstream 선택 시: project 있는 initiative → project row, 없는 initiative → initiative row 개별 표시
    private List<DimensionAggregateRow> findWorkstreamDimensionAggregates(
            Long businessId, int year, EffectiveFilter filter,
            NumberExpression<Long> countExpr, NumberExpression<BigDecimal> potentialExpr) {

        List<Tuple> projectRows = baseMeasureQuery()
                .leftJoin(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .leftJoin(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(year))
                .select(nodeProject.id, nodeProject.name, countExpr, potentialExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(filter),
                        nodeProject.id.isNotNull())
                .groupBy(nodeProject.id, nodeProject.name)
                .fetch();

        // ✅ 직속 initiative: 개별 row로 조회
        List<Tuple> directInitiativeRows = baseMeasureQuery()
                .leftJoin(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .leftJoin(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(year))
                .select(nodeInitiative.id, nodeInitiative.name, countExpr, potentialExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(filter),
                        nodeProject.id.isNull())
                .groupBy(nodeInitiative.id, nodeInitiative.name)
                .fetch();

        List<DimensionAggregateRow> result = new ArrayList<>();
        for (Tuple row : projectRows) {
            result.add(new DimensionAggregateRow(
                    row.get(nodeProject.id),
                    row.get(nodeProject.name),
                    "project", // ✅
                    toLong(row.get(countExpr)),
                    nz(row.get(potentialExpr))));
        }
        for (Tuple row : directInitiativeRows) {
            result.add(new DimensionAggregateRow(
                    row.get(nodeInitiative.id),
                    row.get(nodeInitiative.name),
                    "initiative", // ✅
                    toLong(row.get(countExpr)),
                    nz(row.get(potentialExpr))));
        }
        return result;
    }

    @Override
    public List<DimensionMonthlyRow> findDimensionMonthlyPotential(
            Long businessId, int year, EffectiveFilter filter, DimensionType dimension) {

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

        if (dimension == DimensionType.PROJECT) {
            return findWorkstreamDimensionMonthlyPotential(businessId, year, filter,
                    jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        }

        NumberPath<Long> idExpr = dimensionIdExpr(dimension);
        StringPath nameExpr = dimensionNameExpr(dimension);
        String typeLabel = dimension.name().toLowerCase();

        List<Tuple> rows = baseMeasureQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(idExpr, nameExpr, nodeMeasure.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(filter),
                        idExpr.isNotNull(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(idExpr, nameExpr, nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new DimensionMonthlyRow(
                        row.get(idExpr),
                        row.get(nameExpr),
                        typeLabel, // ✅
                        row.get(nodeMeasure.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    @Override
    public List<DimensionSnapshotRow> findDimensionSnapshotAnnualRows(
            Long businessId, int year, EffectiveFilter filter, DimensionType dimension, CurrencyCode currency) {

        NumberExpression<BigDecimal> jan = measureAnnualForecast.totalAmountJan.sum();
        NumberExpression<BigDecimal> feb = measureAnnualForecast.totalAmountFeb.sum();
        NumberExpression<BigDecimal> mar = measureAnnualForecast.totalAmountMar.sum();
        NumberExpression<BigDecimal> apr = measureAnnualForecast.totalAmountApr.sum();
        NumberExpression<BigDecimal> may = measureAnnualForecast.totalAmountMay.sum();
        NumberExpression<BigDecimal> jun = measureAnnualForecast.totalAmountJun.sum();
        NumberExpression<BigDecimal> jul = measureAnnualForecast.totalAmountJul.sum();
        NumberExpression<BigDecimal> aug = measureAnnualForecast.totalAmountAug.sum();
        NumberExpression<BigDecimal> sep = measureAnnualForecast.totalAmountSep.sum();
        NumberExpression<BigDecimal> oct = measureAnnualForecast.totalAmountOct.sum();
        NumberExpression<BigDecimal> nov = measureAnnualForecast.totalAmountNov.sum();
        NumberExpression<BigDecimal> dec = measureAnnualForecast.totalAmountDec.sum();

        if (dimension == DimensionType.PROJECT) {
            return findWorkstreamDimensionSnapshotAnnualRows(
                    businessId, year, filter, currency, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        }

        NumberPath<Long> idExpr = forecastDimensionIdExpr(dimension);
        StringPath nameExpr = forecastDimensionNameExpr(dimension);
        String typeLabel = dimension.name().toLowerCase();

        List<Tuple> rows = baseForecastQuery()
                .select(measureAnnualForecast.captureForecastMonth, idExpr, nameExpr, measureAnnualForecast.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(forecastScope(businessId, year, currency), forecastEffectiveFilterPredicate(filter), idExpr.isNotNull())
                .groupBy(measureAnnualForecast.captureForecastMonth, idExpr, nameExpr, measureAnnualForecast.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new DimensionSnapshotRow(
                        row.get(measureAnnualForecast.captureForecastMonth),
                        row.get(idExpr),
                        row.get(nameExpr),
                        typeLabel,
                        row.get(measureAnnualForecast.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    // ✅ workstream 선택 시 monthly: project / 직속 initiative 개별 row
    private List<DimensionMonthlyRow> findWorkstreamDimensionMonthlyPotential(
            Long businessId, int year, EffectiveFilter filter,
            NumberExpression<BigDecimal> jan, NumberExpression<BigDecimal> feb,
            NumberExpression<BigDecimal> mar, NumberExpression<BigDecimal> apr,
            NumberExpression<BigDecimal> may, NumberExpression<BigDecimal> jun,
            NumberExpression<BigDecimal> jul, NumberExpression<BigDecimal> aug,
            NumberExpression<BigDecimal> sep, NumberExpression<BigDecimal> oct,
            NumberExpression<BigDecimal> nov, NumberExpression<BigDecimal> dec) {

        List<Tuple> projectRows = baseMeasureQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeProject.id, nodeProject.name, nodeMeasure.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(filter),
                        nodeProject.id.isNotNull(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeProject.id, nodeProject.name, nodeMeasure.currencyCode)
                .fetch();

        // ✅ 직속 initiative 개별 row
        List<Tuple> directInitiativeRows = baseMeasureQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeInitiative.id, nodeInitiative.name, nodeMeasure.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(filter),
                        nodeProject.id.isNull(),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeInitiative.id, nodeInitiative.name, nodeMeasure.currencyCode)
                .fetch();

        List<DimensionMonthlyRow> result = new ArrayList<>();
        for (Tuple row : projectRows) {
            result.add(new DimensionMonthlyRow(
                    row.get(nodeProject.id), row.get(nodeProject.name), "project",
                    row.get(nodeMeasure.currencyCode),
                    nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                    nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                    nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))));
        }
        for (Tuple row : directInitiativeRows) {
            result.add(new DimensionMonthlyRow(
                    row.get(nodeInitiative.id), row.get(nodeInitiative.name), "initiative",
                    row.get(nodeMeasure.currencyCode),
                    nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                    nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                    nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))));
        }
        return result;
    }

    private List<DimensionSnapshotRow> findWorkstreamDimensionSnapshotAnnualRows(
            Long businessId, int year, EffectiveFilter filter, CurrencyCode currency,
            NumberExpression<BigDecimal> jan, NumberExpression<BigDecimal> feb,
            NumberExpression<BigDecimal> mar, NumberExpression<BigDecimal> apr,
            NumberExpression<BigDecimal> may, NumberExpression<BigDecimal> jun,
            NumberExpression<BigDecimal> jul, NumberExpression<BigDecimal> aug,
            NumberExpression<BigDecimal> sep, NumberExpression<BigDecimal> oct,
            NumberExpression<BigDecimal> nov, NumberExpression<BigDecimal> dec) {

        List<Tuple> projectRows = baseForecastQuery()
                .select(measureAnnualForecast.captureForecastMonth, nodeProject.id, nodeProject.name, measureAnnualForecast.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(forecastScope(businessId, year, currency), forecastEffectiveFilterPredicate(filter), measureAnnualForecast.nodeProjectId.isNotNull())
                .groupBy(measureAnnualForecast.captureForecastMonth, nodeProject.id, nodeProject.name, measureAnnualForecast.currencyCode)
                .fetch();

        List<Tuple> directInitiativeRows = baseForecastQuery()
                .select(measureAnnualForecast.captureForecastMonth, nodeInitiative.id, nodeInitiative.name, measureAnnualForecast.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(forecastScope(businessId, year, currency), forecastEffectiveFilterPredicate(filter), measureAnnualForecast.nodeProjectId.isNull())
                .groupBy(measureAnnualForecast.captureForecastMonth, nodeInitiative.id, nodeInitiative.name, measureAnnualForecast.currencyCode)
                .fetch();

        List<DimensionSnapshotRow> result = new ArrayList<>();
        for (Tuple row : projectRows) {
            result.add(new DimensionSnapshotRow(
                    row.get(measureAnnualForecast.captureForecastMonth),
                    row.get(nodeProject.id),
                    row.get(nodeProject.name),
                    "project",
                    row.get(measureAnnualForecast.currencyCode),
                    nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                    nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                    nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))));
        }
        for (Tuple row : directInitiativeRows) {
            result.add(new DimensionSnapshotRow(
                    row.get(measureAnnualForecast.captureForecastMonth),
                    row.get(nodeInitiative.id),
                    row.get(nodeInitiative.name),
                    "initiative",
                    row.get(measureAnnualForecast.currencyCode),
                    nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                    nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                    nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))));
        }
        return result;
    }

    @Override
    public List<LevelAggregateRow> findLevelAggregates(Long businessId, int year, EffectiveFilter effectiveFilter) {
        NumberExpression<Long> countExpr = nodeMeasure.id.countDistinct();
        NumberExpression<BigDecimal> potentialExpr = measurePotentialDetail.totalAmount.sum();
        List<Tuple> rows = baseMeasureQuery()
                .leftJoin(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .leftJoin(measurePotentialDetail).on(
                        measurePotentialDetail.measurePotentialId.eq(measurePotential.id),
                        measurePotentialDetail.year.eq(year))
                .select(nodeMeasure.measureLevelCode, countExpr, potentialExpr)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(effectiveFilter),
                        nodeMeasure.measureLevelCode.in(LEVEL_CODES))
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

        List<Tuple> rows = baseMeasureQuery()
                .join(measurePotential).on(
                        measurePotential.nodeMeasureId.eq(nodeMeasure.id),
                        measurePotential.isActive.isTrue(),
                        excludeAnnualForecastSnapshotPotentialAccounts())
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .select(nodeMeasure.measureLevelCode, nodeMeasure.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(snapshotScope(businessId, year), effectiveFilterPredicate(effectiveFilter),
                        nodeMeasure.measureLevelCode.in(LEVEL_CODES),
                        measurePotentialDetail.year.eq(year))
                .groupBy(nodeMeasure.measureLevelCode, nodeMeasure.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new LevelMonthlyRow(
                        row.get(nodeMeasure.measureLevelCode), row.get(nodeMeasure.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    @Override
    public List<LevelSnapshotRow> findLevelSnapshotAnnualRows(
            Long businessId, int year, EffectiveFilter effectiveFilter, CurrencyCode currency) {
        NumberExpression<BigDecimal> jan = measureAnnualForecast.totalAmountJan.sum();
        NumberExpression<BigDecimal> feb = measureAnnualForecast.totalAmountFeb.sum();
        NumberExpression<BigDecimal> mar = measureAnnualForecast.totalAmountMar.sum();
        NumberExpression<BigDecimal> apr = measureAnnualForecast.totalAmountApr.sum();
        NumberExpression<BigDecimal> may = measureAnnualForecast.totalAmountMay.sum();
        NumberExpression<BigDecimal> jun = measureAnnualForecast.totalAmountJun.sum();
        NumberExpression<BigDecimal> jul = measureAnnualForecast.totalAmountJul.sum();
        NumberExpression<BigDecimal> aug = measureAnnualForecast.totalAmountAug.sum();
        NumberExpression<BigDecimal> sep = measureAnnualForecast.totalAmountSep.sum();
        NumberExpression<BigDecimal> oct = measureAnnualForecast.totalAmountOct.sum();
        NumberExpression<BigDecimal> nov = measureAnnualForecast.totalAmountNov.sum();
        NumberExpression<BigDecimal> dec = measureAnnualForecast.totalAmountDec.sum();

        List<Tuple> rows = baseForecastQuery()
                .select(measureAnnualForecast.captureForecastMonth, measureAnnualForecast.measureLevelCode, measureAnnualForecast.currencyCode,
                        jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec)
                .where(forecastScope(businessId, year, currency), forecastEffectiveFilterPredicate(effectiveFilter),
                        measureAnnualForecast.measureLevelCode.in(SNAPSHOT_LEVEL_CODES))
                .groupBy(measureAnnualForecast.captureForecastMonth, measureAnnualForecast.measureLevelCode, measureAnnualForecast.currencyCode)
                .fetch();

        return rows.stream()
                .map(row -> new LevelSnapshotRow(
                        row.get(measureAnnualForecast.captureForecastMonth),
                        row.get(measureAnnualForecast.measureLevelCode),
                        row.get(measureAnnualForecast.currencyCode),
                        nz(row.get(jan)), nz(row.get(feb)), nz(row.get(mar)), nz(row.get(apr)),
                        nz(row.get(may)), nz(row.get(jun)), nz(row.get(jul)), nz(row.get(aug)),
                        nz(row.get(sep)), nz(row.get(oct)), nz(row.get(nov)), nz(row.get(dec))))
                .toList();
    }

    @Override
    public List<String> findSnapshotCaptureMonths(
            Long businessId, int year, EffectiveFilter effectiveFilter, CurrencyCode currency) {
        return baseForecastQuery()
                .select(measureAnnualForecast.captureForecastMonth)
                .where(forecastScope(businessId, year, currency), forecastEffectiveFilterPredicate(effectiveFilter))
                .groupBy(measureAnnualForecast.captureForecastMonth)
                .fetch();
    }

    private NumberPath<Long> dimensionIdExpr(DimensionType dim) {
        return switch (dim) {
            case MODULE     -> nodeModule.id;
            case WORKSTREAM -> nodeWorkstream.id;
            case PROJECT    -> nodeProject.id;
            case INITIATIVE -> nodeInitiative.id;
            case MEASURE    -> nodeMeasure.id;
        };
    }

    private NumberPath<Long> forecastDimensionIdExpr(DimensionType dim) {
        return switch (dim) {
            case MODULE     -> measureAnnualForecast.nodeModuleId;
            case WORKSTREAM -> measureAnnualForecast.nodeWorkstreamId;
            case PROJECT    -> measureAnnualForecast.nodeProjectId;
            case INITIATIVE -> measureAnnualForecast.nodeInitiativeId;
            case MEASURE    -> measureAnnualForecast.nodeMeasureId;
        };
    }

    private StringPath dimensionNameExpr(DimensionType dim) {
        return switch (dim) {
            case MODULE     -> nodeModule.name;
            case WORKSTREAM -> nodeWorkstream.name;
            case PROJECT    -> nodeProject.name;
            case INITIATIVE -> nodeInitiative.name;
            case MEASURE    -> nodeMeasure.name;
        };
    }

    private StringPath forecastDimensionNameExpr(DimensionType dim) {
        return switch (dim) {
            case MODULE     -> nodeModule.name;
            case WORKSTREAM -> nodeWorkstream.name;
            case PROJECT    -> nodeProject.name;
            case INITIATIVE -> nodeInitiative.name;
            case MEASURE    -> nodeMeasure.name;
        };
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
        if (effectiveFilter == null || effectiveFilter.getType() == FilterType.NONE || effectiveFilter.getId() == null) {
            return null;
        }
        return switch (effectiveFilter.getType()) {
            case MODULE     -> nodeModule.id.eq(effectiveFilter.getId());
            case WORKSTREAM -> nodeWorkstream.id.eq(effectiveFilter.getId());
            case PROJECT    -> nodeProject.id.eq(effectiveFilter.getId());
            case INITIATIVE -> nodeInitiative.id.eq(effectiveFilter.getId());
            case NONE       -> null;
        };
    }

    private BooleanExpression forecastScope(Long businessId, int year, CurrencyCode currency) {
        String yearText = String.valueOf(year);
        return measureAnnualForecast.nodeBusinessId.eq(businessId)
                .and(measureAnnualForecast.captureForecastYear.eq(yearText))
                .and(measureAnnualForecast.targetYear.eq(yearText))
                .and(measureAnnualForecast.currencyCode.eq(currency.getCode()))
                .and(measureAnnualForecast.measureStatusCode.notIn(SNAPSHOT_EXCLUDED_STATUS));
    }

    private BooleanExpression forecastEffectiveFilterPredicate(EffectiveFilter effectiveFilter) {
        if (effectiveFilter == null || effectiveFilter.getType() == FilterType.NONE || effectiveFilter.getId() == null) {
            return null;
        }
        return switch (effectiveFilter.getType()) {
            case MODULE     -> measureAnnualForecast.nodeModuleId.eq(effectiveFilter.getId());
            case WORKSTREAM -> measureAnnualForecast.nodeWorkstreamId.eq(effectiveFilter.getId());
            case PROJECT    -> measureAnnualForecast.nodeProjectId.eq(effectiveFilter.getId());
            case INITIATIVE -> measureAnnualForecast.nodeInitiativeId.eq(effectiveFilter.getId());
            case NONE       -> null;
        };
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

    private JPAQuery<?> baseForecastQuery() {
        return queryFactory
                .from(measureAnnualForecast)
                .leftJoin(nodeModule).on(nodeModule.id.eq(measureAnnualForecast.nodeModuleId))
                .leftJoin(nodeWorkstream).on(nodeWorkstream.id.eq(measureAnnualForecast.nodeWorkstreamId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(measureAnnualForecast.nodeProjectId))
                .leftJoin(nodeInitiative).on(nodeInitiative.id.eq(measureAnnualForecast.nodeInitiativeId))
                .leftJoin(nodeMeasure).on(nodeMeasure.id.eq(measureAnnualForecast.nodeMeasureId));
    }

    private BooleanExpression excludeAnnualForecastSnapshotPotentialAccounts() {
        return measurePotential.measureAccountCode.isNull()
                .or(measurePotential.measureAccountCode.notIn(
                        MeasureAccountExcludedFromManagement.ANNUAL_FORECAST_EXCLUDED_POTENTIAL_ACCOUNT_CODES));
    }

    private BigDecimal nz(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
    private long toLong(Number value) { return value == null ? 0L : value.longValue(); }
}
