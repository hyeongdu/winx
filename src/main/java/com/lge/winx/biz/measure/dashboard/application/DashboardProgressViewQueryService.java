package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardProgressViewQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewQueryPort;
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
public class DashboardProgressViewQueryService implements DashboardProgressViewQueryUseCase {

    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());
    private static final List<Integer> MONTHS_1_TO_12 = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
    private static final DashboardProgressViewQueryPort.EffectiveFilter NONE_FILTER =
            new DashboardProgressViewQueryPort.EffectiveFilter(DashboardProgressViewQueryPort.FilterType.NONE, null);

    private final DashboardProgressViewQueryPort dashboardProgressViewQueryPort;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public ProgressViewResponse getProgressView(
            Long businessId,
            Integer year,
            CurrencyCode currency,
            Long moduleId,
            Long workstreamId,
            Long projectId,
            Long initiativeId) {
        // 1) 입력값 검증
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        // 2) 시간/연도 해석 (currentYear만 허용)
        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        int currentMonth = now.getMonthValue();
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, resolvedYear, requestedCurrency);

        // 3) 필터 우선순위 적용: initiative > project > workstream > module > none
        DashboardProgressViewQueryPort.EffectiveFilter effectiveFilter =
                resolveEffectiveFilter(moduleId, workstreamId, projectId, initiativeId);
        boolean isNoneFilter = effectiveFilter.getType() == DashboardProgressViewQueryPort.FilterType.NONE
                && effectiveFilter.getId() == null;
        log.info(
                "===> [DashboardProgressView] start. businessId={}, year={}, currency={}, effectiveType={}, effectiveId={}, isNoneFilter={}",
                businessId,
                resolvedYear,
                requestedCurrency.getCode(),
                effectiveFilter.getType(),
                effectiveFilter.getId(),
                isNoneFilter);

        // 4) 사업부 전체(total business) + 필터 집계(filtered)를 동시에 계산
        // Potential 데이터가 있는 measure만 계산
        DashboardProgressViewQueryPort.SnapshotTotals businessTotalsRaw =
                dashboardProgressViewQueryPort.findSnapshotTotals(businessId, resolvedYear, NONE_FILTER);
        BigDecimal businessTotalPotential = sumConverted(
                fx, dashboardProgressViewQueryPort.findSnapshotMonthlyPotentialByCurrency(businessId, resolvedYear, NONE_FILTER));
        DashboardProgressViewQueryPort.SnapshotTotals filteredTotalsRaw = isNoneFilter
                ? businessTotalsRaw
                : dashboardProgressViewQueryPort.findSnapshotTotals(businessId, resolvedYear, effectiveFilter);
        BigDecimal filteredTotalPotential = isNoneFilter
                ? businessTotalPotential
                : sumConverted(
                        fx,
                        dashboardProgressViewQueryPort.findSnapshotMonthlyPotentialByCurrency(
                                businessId, resolvedYear, effectiveFilter));

        List<DashboardProgressViewQueryPort.ModuleAggregateRow> moduleAggRows =
                dashboardProgressViewQueryPort.findModuleAggregates(businessId, resolvedYear, effectiveFilter);
        List<DashboardProgressViewQueryPort.LevelAggregateRow> levelAggRows =
                dashboardProgressViewQueryPort.findLevelAggregates(businessId, resolvedYear, effectiveFilter);
        List<DashboardProgressViewQueryPort.ModuleMonthlyRow> moduleMonthlyRows =
                dashboardProgressViewQueryPort.findModuleMonthlyPotential(businessId, resolvedYear, effectiveFilter);
        List<DashboardProgressViewQueryPort.LevelMonthlyRow> levelMonthlyRows =
                dashboardProgressViewQueryPort.findLevelMonthlyPotential(businessId, resolvedYear, effectiveFilter);

        Map<Long, List<BigDecimal>> moduleMonthlyConverted = aggregateModuleMonthlyConverted(fx, moduleMonthlyRows);
        Map<String, List<BigDecimal>> levelMonthlyConverted = aggregateLevelMonthlyConverted(fx, levelMonthlyRows);

        Map<Long, String> moduleScope = isNoneFilter || moduleId == null
                ? dashboardProgressViewQueryPort.findActiveModuleNames(businessId)
                : resolveFilteredModuleScope(moduleAggRows, moduleId);

        // 5) 응답 조립: scope/totals + donut + stacked bar
        ProgressViewResponse response = new ProgressViewResponse();
        response.setAsOf(now.toOffsetDateTime());
        response.setCurrentMonth(currentMonth);
        response.setScope(buildScope(businessId, resolvedYear, currentMonth, moduleId, workstreamId, projectId, initiativeId, effectiveFilter));
        response.setTotals(buildTotals(
                businessTotalsRaw.getMeasureCount(),
                businessTotalPotential,
                filteredTotalsRaw.getMeasureCount(),
                filteredTotalPotential));
        response.setDonutByModule(buildDonutByModule(
                moduleScope,
                moduleAggRows,
                moduleMonthlyConverted,
                businessTotalsRaw.getMeasureCount(),
                businessTotalPotential));
        response.setDonutByLevel(buildDonutByLevel(
                levelAggRows,
                levelMonthlyConverted,
                businessTotalsRaw.getMeasureCount(),
                businessTotalPotential));
        response.setStackedMonthlyByModule(buildStackedByModule(moduleScope, moduleMonthlyConverted, currentMonth));
        response.setStackedMonthlyByLevel(buildStackedByLevel(levelMonthlyConverted, currentMonth));

        log.info(
                "===> [DashboardProgressView] done. businessId={}, year={}, currency={}, isNoneFilter={}, filteredCount={}, filteredPotential={}",
                businessId,
                resolvedYear,
                requestedCurrency.getCode(),
                isNoneFilter,
                filteredTotalsRaw.getMeasureCount(),
                filteredTotalPotential);
        return response;
    }

    /**
     * year는 옵션이며, 현재 버전에서는 currentYear만 허용한다.
     */
    private int resolveAndValidateYear(Integer requestYear, int currentYear) {
        if (requestYear == null) {
            return currentYear;
        }
        if (requestYear != currentYear) {
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    String.format("Only current year is supported. currentYear=%d, requestYear=%d", currentYear, requestYear));
        }
        return requestYear;
    }

    /**
     * 입력 필터에서 실제 집계에 사용할 effectiveFilter를 결정한다.
     * 하위 우선 정책: initiative > project > workstream > module.
     */
    private DashboardProgressViewQueryPort.EffectiveFilter resolveEffectiveFilter(
            Long moduleId, Long workstreamId, Long projectId, Long initiativeId) {
        if (initiativeId != null) {
            return new DashboardProgressViewQueryPort.EffectiveFilter(
                    DashboardProgressViewQueryPort.FilterType.INITIATIVE, initiativeId);
        }
        if (projectId != null) {
            return new DashboardProgressViewQueryPort.EffectiveFilter(
                    DashboardProgressViewQueryPort.FilterType.PROJECT, projectId);
        }
        if (workstreamId != null) {
            return new DashboardProgressViewQueryPort.EffectiveFilter(
                    DashboardProgressViewQueryPort.FilterType.WORKSTREAM, workstreamId);
        }
        if (moduleId != null) {
            return new DashboardProgressViewQueryPort.EffectiveFilter(
                    DashboardProgressViewQueryPort.FilterType.MODULE, moduleId);
        }
        return new DashboardProgressViewQueryPort.EffectiveFilter(DashboardProgressViewQueryPort.FilterType.NONE, null);
    }

    /**
     * scope에는 원본 필터(filterInputs)와 실제 적용 필터(effectiveFilter)를 함께 내려준다.
     */
    private ProgressViewResponse.Scope buildScope(
            Long businessId,
            int year,
            int currentMonth,
            Long moduleId,
            Long workstreamId,
            Long projectId,
            Long initiativeId,
            DashboardProgressViewQueryPort.EffectiveFilter effectiveFilter) {
        ProgressViewResponse.Scope scope = new ProgressViewResponse.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(year);
        scope.setCurrentMonth(currentMonth);

        ProgressViewResponse.FilterInputs inputs = new ProgressViewResponse.FilterInputs();
        inputs.setModuleId(moduleId);
        inputs.setWorkstreamId(workstreamId);
        inputs.setProjectId(projectId);
        inputs.setInitiativeId(initiativeId);
        scope.setFilterInputs(inputs);

        ProgressViewResponse.EffectiveFilter applied = new ProgressViewResponse.EffectiveFilter();
        applied.setType(effectiveFilter.getType().name().toLowerCase());
        applied.setId(effectiveFilter.getId());
        scope.setEffectiveFilter(applied);
        return scope;
    }

    /**
     * donut/table ratio 계산 기준이 되는 business/filtered total을 구성한다.
     */
    private ProgressViewResponse.Totals buildTotals(
            long businessTotalCount,
            BigDecimal businessTotalPotential,
            long filteredTotalCount,
            BigDecimal filteredTotalPotential) {
        ProgressViewResponse.Totals totals = new ProgressViewResponse.Totals();
        totals.setBusinessTotalMeasureCount(businessTotalCount);
        totals.setBusinessTotalPotential(nz(businessTotalPotential));
        totals.setFilteredTotalMeasureCount(filteredTotalCount);
        totals.setFilteredTotalPotential(nz(filteredTotalPotential));
        return totals;
    }

    /**
     * 모듈 도넛/테이블 데이터 구성.
     * 정책: 활성 모듈은 집계값이 0이어도 항상 포함한다.
     * ratio는 business total 기준(0~1)으로 계산한다.
     */
    private ProgressViewResponse.DonutByModule buildDonutByModule(
            Map<Long, String> activeModules,
            List<DashboardProgressViewQueryPort.ModuleAggregateRow> rows,
            Map<Long, List<BigDecimal>> moduleMonthlyConverted,
            long businessTotalCount,
            BigDecimal businessTotalPotential) {
        Map<Long, DashboardProgressViewQueryPort.ModuleAggregateRow> rowByModuleId = new HashMap<>();
        for (DashboardProgressViewQueryPort.ModuleAggregateRow row : rows) {
            if (row.getModuleId() != null) {
                rowByModuleId.put(row.getModuleId(), row);
            }
        }

        ProgressViewResponse.DonutByModule donut = new ProgressViewResponse.DonutByModule();
        donut.setBusinessTotals(buildBusinessTotals(businessTotalCount, businessTotalPotential));

        List<ProgressViewResponse.ModuleItem> items = new ArrayList<>();
        for (Map.Entry<Long, String> module : activeModules.entrySet()) {
            DashboardProgressViewQueryPort.ModuleAggregateRow row = rowByModuleId.get(module.getKey());
            long count = row == null ? 0L : row.getMeasureCount();
            BigDecimal potential = sumMonthly(moduleMonthlyConverted.get(module.getKey()));

            ProgressViewResponse.ModuleItem item = new ProgressViewResponse.ModuleItem();
            item.setModuleId(module.getKey());
            item.setModuleName(module.getValue());
            item.setMeasureCount(count);
            item.setPotentialTotal(potential);
            item.setCountRatio(ratio(count, businessTotalCount));
            item.setAmountRatio(ratio(potential, businessTotalPotential));
            items.add(item);
        }
        items.sort(Comparator.comparing(
                ProgressViewResponse.ModuleItem::getModuleName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        donut.setItems(items);
        return donut;
    }

    /**
     * 레벨 도넛/테이블 데이터 구성.
     * 정책: IL1~IL4를 고정으로 모두 포함한다(값이 없어도 0).
     */
    private ProgressViewResponse.DonutByLevel buildDonutByLevel(
            List<DashboardProgressViewQueryPort.LevelAggregateRow> rows,
            Map<String, List<BigDecimal>> levelMonthlyConverted,
            long businessTotalCount,
            BigDecimal businessTotalPotential) {
        Map<String, DashboardProgressViewQueryPort.LevelAggregateRow> rowByLevel = new LinkedHashMap<>();
        for (DashboardProgressViewQueryPort.LevelAggregateRow row : rows) {
            rowByLevel.put(row.getLevelCode(), row);
        }

        ProgressViewResponse.DonutByLevel donut = new ProgressViewResponse.DonutByLevel();
        donut.setBusinessTotals(buildBusinessTotals(businessTotalCount, businessTotalPotential));

        List<ProgressViewResponse.LevelItem> items = new ArrayList<>();
        for (String levelCode : LEVEL_CODES) {
            DashboardProgressViewQueryPort.LevelAggregateRow row = rowByLevel.get(levelCode);
            long count = row == null ? 0L : row.getMeasureCount();
            BigDecimal potential = sumMonthly(levelMonthlyConverted.get(levelCode));

            ProgressViewResponse.LevelItem item = new ProgressViewResponse.LevelItem();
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

    /**
     * 모듈별 월 스택 차트 구성.
     * 정책: 월은 항상 1~12 전체를 반환하고, currentMonth를 별도 제공한다.
     */
    private ProgressViewResponse.StackedMonthlyByModule buildStackedByModule(
            Map<Long, String> activeModules,
            Map<Long, List<BigDecimal>> moduleMonthlyConverted,
            int currentMonth) {
        ProgressViewResponse.StackedMonthlyByModule result = new ProgressViewResponse.StackedMonthlyByModule();
        result.setMonths(months1to12());
        result.setCurrentMonth(currentMonth);

        List<ProgressViewResponse.ModuleSeries> series = new ArrayList<>();
        for (Map.Entry<Long, String> module : activeModules.entrySet()) {
            ProgressViewResponse.ModuleSeries s = new ProgressViewResponse.ModuleSeries();
            s.setModuleId(module.getKey());
            s.setModuleName(module.getValue());
            s.setValues(moduleMonthlyConverted.getOrDefault(module.getKey(), zeroMonths()));
            series.add(s);
        }
        series.sort(Comparator.comparing(
                ProgressViewResponse.ModuleSeries::getModuleName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        result.setSeries(series);
        return result;
    }

    /**
     * 레벨별 월 스택 차트 구성.
     * 정책: IL1~IL4를 고정 시리즈로 반환한다.
     */
    private ProgressViewResponse.StackedMonthlyByLevel buildStackedByLevel(
            Map<String, List<BigDecimal>> levelMonthlyConverted,
            int currentMonth) {
        ProgressViewResponse.StackedMonthlyByLevel result = new ProgressViewResponse.StackedMonthlyByLevel();
        result.setMonths(months1to12());
        result.setCurrentMonth(currentMonth);

        List<ProgressViewResponse.LevelSeries> series = new ArrayList<>();
        for (String levelCode : LEVEL_CODES) {
            ProgressViewResponse.LevelSeries s = new ProgressViewResponse.LevelSeries();
            s.setLevelCode(levelCode);
            s.setLevelName(levelName(levelCode));
            s.setValues(levelMonthlyConverted.getOrDefault(levelCode, zeroMonths()));
            series.add(s);
        }
        result.setSeries(series);
        return result;
    }

    private ProgressViewResponse.BusinessTotals buildBusinessTotals(long count, BigDecimal potential) {
        ProgressViewResponse.BusinessTotals totals = new ProgressViewResponse.BusinessTotals();
        totals.setMeasureCount(count);
        totals.setPotentialTotal(nz(potential));
        return totals;
    }

    private Map<Long, String> resolveFilteredModuleScope(
            List<DashboardProgressViewQueryPort.ModuleAggregateRow> moduleAggRows,
            Long moduleId) {
        for (DashboardProgressViewQueryPort.ModuleAggregateRow row : moduleAggRows) {
            if (moduleId.equals(row.getModuleId())) {
                return Map.of(moduleId, row.getModuleName());
            }
        }
        return Map.of();
    }

    private Map<Long, List<BigDecimal>> aggregateModuleMonthlyConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewQueryPort.ModuleMonthlyRow> rows) {
        Map<Long, List<BigDecimal>> result = new HashMap<>();
        for (DashboardProgressViewQueryPort.ModuleMonthlyRow row : rows) {
            if (row.getModuleId() == null) {
                continue;
            }
            List<BigDecimal> converted = fx.convertMonthly(row.getCurrencyCode(), monthlyValues(row));
            result.computeIfAbsent(row.getModuleId(), key -> zeroMonths());
            addMonthly(result.get(row.getModuleId()), converted);
        }
        return result;
    }

    private Map<String, List<BigDecimal>> aggregateLevelMonthlyConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewQueryPort.LevelMonthlyRow> rows) {
        Map<String, List<BigDecimal>> result = new HashMap<>();
        for (DashboardProgressViewQueryPort.LevelMonthlyRow row : rows) {
            if (row.getLevelCode() == null) {
                continue;
            }
            List<BigDecimal> converted = fx.convertMonthly(row.getCurrencyCode(), monthlyValues(row));
            result.computeIfAbsent(row.getLevelCode(), key -> zeroMonths());
            addMonthly(result.get(row.getLevelCode()), converted);
        }
        return result;
    }

    private BigDecimal sumConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewQueryPort.CurrencyMonthlyAmountRow> rows) {
        BigDecimal total = BigDecimal.ZERO;
        for (DashboardProgressViewQueryPort.CurrencyMonthlyAmountRow row : rows) {
            total = total.add(fx.sumConvertedMonthly(row.getCurrencyCode(), monthlyValues(row)));
        }
        return total;
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewQueryPort.ModuleMonthlyRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewQueryPort.LevelMonthlyRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewQueryPort.CurrencyMonthlyAmountRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<Integer> months1to12() {
        return MONTHS_1_TO_12;
    }

    private List<BigDecimal> zeroMonths() {
        List<BigDecimal> values = new ArrayList<>(12);
        for (int i = 0; i < 12; i++) {
            values.add(BigDecimal.ZERO);
        }
        return values;
    }

    private void addMonthly(List<BigDecimal> target, List<BigDecimal> source) {
        for (int i = 0; i < 12; i++) {
            target.set(i, nz(target.get(i)).add(nz(source.get(i))));
        }
    }

    private BigDecimal sumMonthly(List<BigDecimal> monthlyValues) {
        if (monthlyValues == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal value : monthlyValues) {
            sum = sum.add(nz(value));
        }
        return sum;
    }

    private String levelName(String levelCode) {
        try {
            return MeasureLevelCode.fromCode(levelCode).getGateLevelName();
        } catch (Exception ignored) {
            return levelCode;
        }
    }

    /**
     * count ratio 계산 (0~1).
     */
    private BigDecimal ratio(long value, long total) {
        if (total <= 0L) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(value)
                .divide(BigDecimal.valueOf(total), 6, RoundingMode.HALF_UP);
    }

    /**
     * amount ratio 계산 (0~1).
     */
    private BigDecimal ratio(BigDecimal value, BigDecimal total) {
        BigDecimal safeValue = nz(value);
        BigDecimal safeTotal = nz(total);
        if (safeTotal.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return safeValue.divide(safeTotal, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
