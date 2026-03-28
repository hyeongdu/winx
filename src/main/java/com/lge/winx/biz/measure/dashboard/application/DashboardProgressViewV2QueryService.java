package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewV2Response;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardProgressViewV2QueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewV2QueryPort;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewV2QueryPort.DimensionType;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewV2QueryPort.EffectiveFilter;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardProgressViewV2QueryService implements DashboardProgressViewV2QueryUseCase {

    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());
    private static final List<Integer> MONTHS_1_TO_12 = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
    private static final EffectiveFilter NONE_FILTER =
            new EffectiveFilter(DashboardProgressViewV2QueryPort.FilterType.NONE, null);

    private final DashboardProgressViewV2QueryPort port;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public ProgressViewV2Response getProgressView(
            Long businessId, Integer year, CurrencyCode currency,
            Long moduleId, Long workstreamId, Long projectId, Long initiativeId) {

        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        int currentMonth = now.getMonthValue();
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, resolvedYear, requestedCurrency);

        EffectiveFilter effectiveFilter = resolveEffectiveFilter(moduleId, workstreamId, projectId, initiativeId);
        DimensionType dimension = resolveDimension(effectiveFilter);
        boolean isNoneFilter = effectiveFilter.getType() == DashboardProgressViewV2QueryPort.FilterType.NONE;

        log.info("===> [DashboardProgressViewV2] start. businessId={}, year={}, currency={}, effectiveType={}, dimension={}",
                businessId, resolvedYear, requestedCurrency.getCode(), effectiveFilter.getType(), dimension);

        // business total (항상 NONE_FILTER 기준)
        DashboardProgressViewV2QueryPort.SnapshotTotals businessTotalsRaw =
                port.findSnapshotTotals(businessId, resolvedYear, NONE_FILTER);
        BigDecimal businessTotalPotential = sumConverted(
                fx, port.findSnapshotMonthlyPotentialByCurrency(businessId, resolvedYear, NONE_FILTER));

        // filtered total
        DashboardProgressViewV2QueryPort.SnapshotTotals filteredTotalsRaw = isNoneFilter
                ? businessTotalsRaw
                : port.findSnapshotTotals(businessId, resolvedYear, effectiveFilter);
        BigDecimal filteredTotalPotential = isNoneFilter
                ? businessTotalPotential
                : sumConverted(fx, port.findSnapshotMonthlyPotentialByCurrency(businessId, resolvedYear, effectiveFilter));

        // dimension 집계
        List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> dimAggRows =
                port.findDimensionAggregates(businessId, resolvedYear, effectiveFilter, dimension);
        List<DashboardProgressViewV2QueryPort.DimensionMonthlyRow> dimMonthlyRows =
                port.findDimensionMonthlyPotential(businessId, resolvedYear, effectiveFilter, dimension);
        Map<Long, List<BigDecimal>> dimMonthlyConverted = aggregateDimensionMonthlyConverted(fx, dimMonthlyRows);

        // level 집계 (항상 동일)
        List<DashboardProgressViewV2QueryPort.LevelAggregateRow> levelAggRows =
                port.findLevelAggregates(businessId, resolvedYear, effectiveFilter);
        List<DashboardProgressViewV2QueryPort.LevelMonthlyRow> levelMonthlyRows =
                port.findLevelMonthlyPotential(businessId, resolvedYear, effectiveFilter);
        Map<String, List<BigDecimal>> levelMonthlyConverted = aggregateLevelMonthlyConverted(fx, levelMonthlyRows);

        // 응답 조립
        ProgressViewV2Response response = new ProgressViewV2Response();
        response.setAsOf(now.toOffsetDateTime());
        response.setCurrentMonth(currentMonth);
        response.setScope(buildScope(businessId, resolvedYear, currentMonth,
                moduleId, workstreamId, projectId, initiativeId, effectiveFilter));
        response.setTotals(buildTotals(
                businessTotalsRaw.getMeasureCount(), businessTotalPotential,
                filteredTotalsRaw.getMeasureCount(), filteredTotalPotential));
        response.setActiveDimension(dimension.name().toLowerCase());
        response.setDonutByDimension(buildDonutByDimension(
                dimAggRows, dimMonthlyConverted,
                businessTotalsRaw.getMeasureCount(), businessTotalPotential));
        response.setDonutByLevel(buildDonutByLevel(
                levelAggRows, levelMonthlyConverted,
                businessTotalsRaw.getMeasureCount(), businessTotalPotential));
        response.setStackedMonthlyByDimension(buildStackedByDimension(dimAggRows, dimMonthlyConverted, currentMonth));
        response.setStackedMonthlyByLevel(buildStackedByLevel(levelMonthlyConverted, currentMonth));

        log.info("===> [DashboardProgressViewV2] done. businessId={}, dimension={}, filteredCount={}",
                businessId, dimension, filteredTotalsRaw.getMeasureCount());
        return response;
    }

    private DimensionType resolveDimension(EffectiveFilter effectiveFilter) {
        return switch (effectiveFilter.getType()) {
            case NONE       -> DimensionType.MODULE;
            case MODULE     -> DimensionType.WORKSTREAM;
            case WORKSTREAM -> DimensionType.PROJECT;   // 직속 initiative는 adapter에서 sentinel(-1)로 처리
            case PROJECT    -> DimensionType.INITIATIVE;
            case INITIATIVE -> DimensionType.MEASURE;
        };
    }

    private EffectiveFilter resolveEffectiveFilter(
            Long moduleId, Long workstreamId, Long projectId, Long initiativeId) {
        if (initiativeId != null) return new EffectiveFilter(DashboardProgressViewV2QueryPort.FilterType.INITIATIVE, initiativeId);
        if (projectId != null)    return new EffectiveFilter(DashboardProgressViewV2QueryPort.FilterType.PROJECT, projectId);
        if (workstreamId != null) return new EffectiveFilter(DashboardProgressViewV2QueryPort.FilterType.WORKSTREAM, workstreamId);
        if (moduleId != null)     return new EffectiveFilter(DashboardProgressViewV2QueryPort.FilterType.MODULE, moduleId);
        return NONE_FILTER;
    }

    private int resolveAndValidateYear(Integer requestYear, int currentYear) {
        if (requestYear == null) return currentYear;
        if (requestYear != currentYear) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    String.format("Only current year is supported. currentYear=%d, requestYear=%d", currentYear, requestYear));
        }
        return requestYear;
    }

    // ── build 메서드 ────────────────────────────────────────

    private ProgressViewV2Response.Scope buildScope(
            Long businessId, int year, int currentMonth,
            Long moduleId, Long workstreamId, Long projectId, Long initiativeId,
            EffectiveFilter effectiveFilter) {
        ProgressViewV2Response.Scope scope = new ProgressViewV2Response.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(year);
        scope.setCurrentMonth(currentMonth);

        ProgressViewV2Response.FilterInputs inputs = new ProgressViewV2Response.FilterInputs();
        inputs.setModuleId(moduleId);
        inputs.setWorkstreamId(workstreamId);
        inputs.setProjectId(projectId);
        inputs.setInitiativeId(initiativeId);
        scope.setFilterInputs(inputs);

        ProgressViewV2Response.EffectiveFilter applied = new ProgressViewV2Response.EffectiveFilter();
        applied.setType(effectiveFilter.getType().name().toLowerCase());
        applied.setId(effectiveFilter.getId());
        scope.setEffectiveFilter(applied);
        return scope;
    }

    private ProgressViewV2Response.Totals buildTotals(
            long businessTotalCount, BigDecimal businessTotalPotential,
            long filteredTotalCount, BigDecimal filteredTotalPotential) {
        ProgressViewV2Response.Totals totals = new ProgressViewV2Response.Totals();
        totals.setBusinessTotalMeasureCount(businessTotalCount);
        totals.setBusinessTotalPotential(nz(businessTotalPotential));
        totals.setFilteredTotalMeasureCount(filteredTotalCount);
        totals.setFilteredTotalPotential(nz(filteredTotalPotential));
        return totals;
    }

    private ProgressViewV2Response.DonutByDimension buildDonutByDimension(
            List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> rows,
            Map<Long, List<BigDecimal>> monthlyConverted,
            long businessTotalCount, BigDecimal businessTotalPotential) {

        ProgressViewV2Response.DonutByDimension donut = new ProgressViewV2Response.DonutByDimension();
        donut.setBusinessTotals(buildBusinessTotals(businessTotalCount, businessTotalPotential));

        List<ProgressViewV2Response.DimensionItem> items = new ArrayList<>();
        for (DashboardProgressViewV2QueryPort.DimensionAggregateRow row : rows) {
            BigDecimal potential = sumMonthly(monthlyConverted.get(row.getId()));
            ProgressViewV2Response.DimensionItem item = new ProgressViewV2Response.DimensionItem();
            item.setId(row.getId());
            item.setName(row.getName());
            item.setType(row.getType());
            item.setMeasureCount(row.getMeasureCount());
            item.setPotentialTotal(potential);
            item.setCountRatio(ratio(row.getMeasureCount(), businessTotalCount));
            item.setAmountRatio(ratio(potential, businessTotalPotential));
            items.add(item);
        }
        items.sort(Comparator.comparing(
                ProgressViewV2Response.DimensionItem::getName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        donut.setItems(items);
        return donut;
    }

    private ProgressViewV2Response.DonutByLevel buildDonutByLevel(
            List<DashboardProgressViewV2QueryPort.LevelAggregateRow> rows,
            Map<String, List<BigDecimal>> levelMonthlyConverted,
            long businessTotalCount, BigDecimal businessTotalPotential) {

        Map<String, DashboardProgressViewV2QueryPort.LevelAggregateRow> rowByLevel = new LinkedHashMap<>();
        for (DashboardProgressViewV2QueryPort.LevelAggregateRow row : rows) {
            rowByLevel.put(row.getLevelCode(), row);
        }

        ProgressViewV2Response.DonutByLevel donut = new ProgressViewV2Response.DonutByLevel();
        donut.setBusinessTotals(buildBusinessTotals(businessTotalCount, businessTotalPotential));

        List<ProgressViewV2Response.LevelItem> items = new ArrayList<>();
        for (String levelCode : LEVEL_CODES) {
            DashboardProgressViewV2QueryPort.LevelAggregateRow row = rowByLevel.get(levelCode);
            long count = row == null ? 0L : row.getMeasureCount();
            BigDecimal potential = sumMonthly(levelMonthlyConverted.get(levelCode));

            ProgressViewV2Response.LevelItem item = new ProgressViewV2Response.LevelItem();
            item.setLevelCode(levelCode);
            item.setLevelName(levelName(levelCode));
            item.setMeasureCount(count);
            item.setPotentialTotal(potential);
            item.setCountRatio(ratio(count, businessTotalCount));
            item.setAmountRatio(ratio(potential, businessTotalPotential));
            items.add(item);
        }
        donut.setItems(items);
        return donut;
    }

    private ProgressViewV2Response.StackedMonthlyByDimension buildStackedByDimension(
            List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> rows,
            Map<Long, List<BigDecimal>> monthlyConverted,
            int currentMonth) {

        ProgressViewV2Response.StackedMonthlyByDimension result = new ProgressViewV2Response.StackedMonthlyByDimension();
        result.setMonths(MONTHS_1_TO_12);
        result.setCurrentMonth(currentMonth);

        List<ProgressViewV2Response.DimensionSeries> series = new ArrayList<>();
        for (DashboardProgressViewV2QueryPort.DimensionAggregateRow row : rows) {
            ProgressViewV2Response.DimensionSeries s = new ProgressViewV2Response.DimensionSeries();
            s.setId(row.getId());
            s.setName(row.getName());
            s.setType(row.getType());
            s.setValues(monthlyConverted.getOrDefault(row.getId(), zeroMonths()));
            series.add(s);
        }
        series.sort(Comparator.comparing(
                ProgressViewV2Response.DimensionSeries::getName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        result.setSeries(series);
        return result;
    }

    private ProgressViewV2Response.StackedMonthlyByLevel buildStackedByLevel(
            Map<String, List<BigDecimal>> levelMonthlyConverted, int currentMonth) {

        ProgressViewV2Response.StackedMonthlyByLevel result = new ProgressViewV2Response.StackedMonthlyByLevel();
        result.setMonths(MONTHS_1_TO_12);
        result.setCurrentMonth(currentMonth);

        List<ProgressViewV2Response.LevelSeries> series = new ArrayList<>();
        for (String levelCode : LEVEL_CODES) {
            ProgressViewV2Response.LevelSeries s = new ProgressViewV2Response.LevelSeries();
            s.setLevelCode(levelCode);
            s.setLevelName(levelName(levelCode));
            s.setValues(levelMonthlyConverted.getOrDefault(levelCode, zeroMonths()));
            series.add(s);
        }
        result.setSeries(series);
        return result;
    }

    private ProgressViewV2Response.BusinessTotals buildBusinessTotals(long count, BigDecimal potential) {
        ProgressViewV2Response.BusinessTotals totals = new ProgressViewV2Response.BusinessTotals();
        totals.setMeasureCount(count);
        totals.setPotentialTotal(nz(potential));
        return totals;
    }

    // ── 집계 헬퍼 ────────────────────────────────────────────

    private Map<Long, List<BigDecimal>> aggregateDimensionMonthlyConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewV2QueryPort.DimensionMonthlyRow> rows) {
        Map<Long, List<BigDecimal>> result = new HashMap<>();
        for (DashboardProgressViewV2QueryPort.DimensionMonthlyRow row : rows) {
            if (row.getId() == null) continue;
            List<BigDecimal> converted = fx.convertMonthly(row.getCurrencyCode(), monthlyValues(row));
            result.computeIfAbsent(row.getId(), k -> zeroMonths());
            addMonthly(result.get(row.getId()), converted);
        }
        return result;
    }

    private Map<String, List<BigDecimal>> aggregateLevelMonthlyConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewV2QueryPort.LevelMonthlyRow> rows) {
        Map<String, List<BigDecimal>> result = new HashMap<>();
        for (DashboardProgressViewV2QueryPort.LevelMonthlyRow row : rows) {
            if (row.getLevelCode() == null) continue;
            List<BigDecimal> converted = fx.convertMonthly(row.getCurrencyCode(), monthlyValues(row));
            result.computeIfAbsent(row.getLevelCode(), k -> zeroMonths());
            addMonthly(result.get(row.getLevelCode()), converted);
        }
        return result;
    }

    private BigDecimal sumConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewV2QueryPort.CurrencyMonthlyAmountRow> rows) {
        BigDecimal total = BigDecimal.ZERO;
        for (DashboardProgressViewV2QueryPort.CurrencyMonthlyAmountRow row : rows) {
            total = total.add(fx.sumConvertedMonthly(row.getCurrencyCode(), monthlyValues(row)));
        }
        return total;
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewV2QueryPort.DimensionMonthlyRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewV2QueryPort.LevelMonthlyRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewV2QueryPort.CurrencyMonthlyAmountRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> zeroMonths() {
        List<BigDecimal> values = new ArrayList<>(12);
        for (int i = 0; i < 12; i++) values.add(BigDecimal.ZERO);
        return values;
    }

    private void addMonthly(List<BigDecimal> target, List<BigDecimal> source) {
        for (int i = 0; i < 12; i++) target.set(i, nz(target.get(i)).add(nz(source.get(i))));
    }

    private BigDecimal sumMonthly(List<BigDecimal> monthlyValues) {
        if (monthlyValues == null) return BigDecimal.ZERO;
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : monthlyValues) sum = sum.add(nz(v));
        return sum;
    }

    private String levelName(String levelCode) {
        try { return MeasureLevelCode.fromCode(levelCode).getGateLevelName(); }
        catch (Exception ignored) { return levelCode; }
    }

    private BigDecimal ratio(long value, long total) {
        if (total <= 0L) return BigDecimal.ZERO;
        return BigDecimal.valueOf(value).divide(BigDecimal.valueOf(total), 6, RoundingMode.HALF_UP);
    }

    private BigDecimal ratio(BigDecimal value, BigDecimal total) {
        BigDecimal safeTotal = nz(total);
        if (safeTotal.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return nz(value).divide(safeTotal, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}