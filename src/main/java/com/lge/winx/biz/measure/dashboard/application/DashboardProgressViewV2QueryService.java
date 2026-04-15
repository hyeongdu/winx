package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import com.lge.winx.biz.biznodes.application.port.NodeSelectQueryUseCase;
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
import java.util.HashSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
    private final NodeSelectQueryUseCase nodeSelectQueryUseCase;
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

        log.info("===> [DashboardProgressViewV2] start. businessId={}, year={}, currency={}, filter={}({}), dimension={}",
                businessId, resolvedYear, requestedCurrency.getCode(), effectiveFilter.getType(), effectiveFilter.getId(), dimension);

        // 현재 필터 범위에 포함되는 measure 수와 potential 연간 합계를 조회한다.
        // potential 금액은 currency 별 월데이터를 가져온 뒤, 요청 통화 기준 월별 환율을 적용해 합산한다.
        long filteredTotalCount = port.findSnapshotTotals(businessId, resolvedYear, effectiveFilter);
        BigDecimal filteredTotalPotential =
                sumConverted(fx, port.findSnapshotMonthlyPotentialByCurrency(businessId, resolvedYear, effectiveFilter));
        log.debug("[DashboardProgressViewV2] Total summary: count={}, potential={}", filteredTotalCount, filteredTotalPotential);

        // dimension 집계
        // 현재 활성 dimension(module/workstream/project/initiative/measure) 기준으로
        // 각 항목의 measure 수와 monthly potential 원천 데이터를 조회한다.
        // monthly potential 원천 데이터는 donut 금액 계산과 live annual total 계산에 함께 사용한다.
        // 각 항목의 Measure 개수와 단순 합계 금액
        List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> dimAggRows =
                port.findDimensionAggregates(businessId, resolvedYear, effectiveFilter, dimension);
        dimAggRows = mergeDimensionAggregateRows(
                dimAggRows,
                loadActiveDimensionOptions(businessId, effectiveFilter, dimension),
                dimension);
        // 각 항목의 월별 potential 원천 데이터 (1~12월)
        List<DashboardProgressViewV2QueryPort.DimensionMonthlyRow> dimMonthlyRows =
                port.findDimensionMonthlyPotential(businessId, resolvedYear, effectiveFilter, dimension);
        // 각 항목의 월별 potential 원천 데이터를 요청 통화 기준으로 변환한 뒤, 월별로 집계
        Map<Long, List<BigDecimal>> dimMonthlyConverted = aggregateDimensionMonthlyConverted(fx, dimMonthlyRows);
        // 각 항목의 월별 potential 원천 데이터를 요청 통화 기준으로 변환한 뒤, 연간 합계
        Map<Long, BigDecimal> dimLiveAnnualTotals = aggregateDimensionAnnualConverted(fx, dimMonthlyRows);
        // measure_annual_forecast 에 저장된 snapshot 데이터를 dimension 기준으로 다시 묶어온다.
        List<DashboardProgressViewV2QueryPort.DimensionSnapshotRow> dimSnapshotRows =
                port.findDimensionSnapshotAnnualRows(
                        businessId, resolvedYear, effectiveFilter, dimension, requestedCurrency);
        log.debug(
                "[DashboardProgressViewV2] Dimension data: items={}, liveDimensions={}, liveCurrencies={}",
                dimAggRows.size(),
                dimMonthlyRows.stream()
                        .map(DashboardProgressViewV2QueryPort.DimensionMonthlyRow::getId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .count(),
                dimMonthlyRows.stream()
                        .map(DashboardProgressViewV2QueryPort.DimensionMonthlyRow::getCurrencyCode)
                        .filter(Objects::nonNull)
                        .distinct()
                        .count());

        // level 집계 (항상 동일)
        // level(IL1~IL4) 기준도 동일하게 현행화 potential 원천 데이터와 snapshot annual forecast 데이터를 각각 조회한다.
        List<DashboardProgressViewV2QueryPort.LevelAggregateRow> levelAggRows =
                port.findLevelAggregates(businessId, resolvedYear, effectiveFilter);
        List<DashboardProgressViewV2QueryPort.LevelMonthlyRow> levelMonthlyRows =
                port.findLevelMonthlyPotential(businessId, resolvedYear, effectiveFilter);
        Map<String, List<BigDecimal>> levelMonthlyConverted = aggregateLevelMonthlyConverted(fx, levelMonthlyRows);
        Map<String, BigDecimal> levelLiveAnnualTotals = aggregateLevelAnnualConverted(fx, levelMonthlyRows);
        List<DashboardProgressViewV2QueryPort.LevelSnapshotRow> levelSnapshotRows =
                port.findLevelSnapshotAnnualRows(
                        businessId, resolvedYear, effectiveFilter, requestedCurrency);
        // snapshot 이 존재하는 capture month 목록으로 어떤 달에 snapshot/live/0 을 채울지 결정한다.
        Set<Integer> snapshotMonths =
                parseSnapshotMonths(
                        port.findSnapshotCaptureMonths(
                                businessId, resolvedYear, effectiveFilter, requestedCurrency));
        // live month 규칙:
        // - 이전달 snapshot 이 있으면 현재달을 live 로 사용
        // - 이전달 snapshot 이 없으면 이전달을 live 로 사용
        int liveMonth = resolveLiveMonth(currentMonth, snapshotMonths);
        log.debug("[DashboardProgressViewV2] Snapshot months found: {}", snapshotMonths);

        // 응답 조립
        ProgressViewV2Response response = new ProgressViewV2Response();
        response.setAsOf(now.toOffsetDateTime());
        response.setCurrentMonth(currentMonth);
        response.setScope(buildScope(businessId, resolvedYear, currentMonth,
                moduleId, workstreamId, projectId, initiativeId, effectiveFilter));
        response.setTotals(buildTotals(
                filteredTotalCount, filteredTotalPotential));
        response.setActiveDimension(dimension.name().toLowerCase());
        response.setDonutByDimension(buildDonutByDimension(
                dimAggRows, dimMonthlyConverted,
                filteredTotalCount, filteredTotalPotential));
        response.setDonutByLevel(buildDonutByLevel(
                levelAggRows, levelMonthlyConverted,
                filteredTotalCount, filteredTotalPotential));
        response.setStackedMonthlyByDimension(buildStackedByDimension(
                dimAggRows, dimSnapshotRows, dimLiveAnnualTotals, snapshotMonths, currentMonth, liveMonth));
        response.setStackedMonthlyByLevel(buildStackedByLevel(
                levelSnapshotRows, levelLiveAnnualTotals, snapshotMonths, currentMonth, liveMonth));

        log.info("===> [DashboardProgressViewV2] done. businessId={}, dimension={}, filteredCount={}",
                businessId, dimension, filteredTotalCount);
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

    private List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> mergeDimensionAggregateRows(
            List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> aggregateRows,
            List<ActiveDimensionOption> activeOptions,
            DimensionType dimension) {
        if (dimension == DimensionType.MEASURE || activeOptions.isEmpty()) {
            return aggregateRows;
        }

        Map<Long, DashboardProgressViewV2QueryPort.DimensionAggregateRow> aggregateById = new LinkedHashMap<>();
        for (DashboardProgressViewV2QueryPort.DimensionAggregateRow row : aggregateRows) {
            aggregateById.put(row.getId(), row);
        }

        List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> merged = new ArrayList<>();
        for (ActiveDimensionOption option : activeOptions) {
            DashboardProgressViewV2QueryPort.DimensionAggregateRow existing = aggregateById.get(option.id());
            merged.add(existing != null
                    ? existing
                    : new DashboardProgressViewV2QueryPort.DimensionAggregateRow(
                            option.id(),
                            option.name(),
                            option.type(),
                            0L,
                            BigDecimal.ZERO));
        }

        log.debug(
                "[DashboardProgressViewV2] merged active dimension options. dimension={}, activeOptions={}, aggregateRows={}, mergedRows={}",
                dimension, activeOptions.size(), aggregateRows.size(), merged.size());
        return merged;
    }

    private List<ActiveDimensionOption> loadActiveDimensionOptions(
            Long businessId,
            EffectiveFilter effectiveFilter,
            DimensionType dimension) {
        return switch (dimension) {
            case MODULE -> toActiveOptions(nodeSelectQueryUseCase.getModules(businessId), "module");
            case WORKSTREAM -> effectiveFilter.getType() == DashboardProgressViewV2QueryPort.FilterType.MODULE
                    && effectiveFilter.getId() != null
                    ? toActiveOptions(nodeSelectQueryUseCase.getWorkstreams(effectiveFilter.getId()), "workstream")
                    : List.of();
            case PROJECT -> loadWorkstreamChildOptions(effectiveFilter);
            case INITIATIVE -> effectiveFilter.getType() == DashboardProgressViewV2QueryPort.FilterType.PROJECT
                    && effectiveFilter.getId() != null
                    ? toActiveOptions(nodeSelectQueryUseCase.getInitiatives(null, effectiveFilter.getId()), "initiative")
                    : List.of();
            case MEASURE -> List.of();
        };
    }

    private List<ActiveDimensionOption> loadWorkstreamChildOptions(EffectiveFilter effectiveFilter) {
        if (effectiveFilter.getType() != DashboardProgressViewV2QueryPort.FilterType.WORKSTREAM
                || effectiveFilter.getId() == null) {
            return List.of();
        }

        List<ActiveDimensionOption> result = new ArrayList<>();
        result.addAll(toActiveOptions(nodeSelectQueryUseCase.getProjects(effectiveFilter.getId()), "project"));
        result.addAll(toActiveOptions(nodeSelectQueryUseCase.getInitiatives(effectiveFilter.getId(), null), "initiative"));
        return result;
    }

    private List<ActiveDimensionOption> toActiveOptions(
            List<NodeSelectOptionResponse> options,
            String type) {
        return options.stream()
                .map(option -> new ActiveDimensionOption(option.getId(), option.getName(), type))
                .toList();
    }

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
            long filteredTotalCount, BigDecimal filteredTotalPotential) {
        ProgressViewV2Response.Totals totals = new ProgressViewV2Response.Totals();
        totals.setFilteredTotalMeasureCount(filteredTotalCount);
        totals.setFilteredTotalPotential(nz(filteredTotalPotential));
        return totals;
    }

    private ProgressViewV2Response.DonutByDimension buildDonutByDimension(
            List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> rows,
            Map<Long, List<BigDecimal>> monthlyConverted,
            long filteredTotalCount, BigDecimal filteredTotalPotential) {

        ProgressViewV2Response.DonutByDimension donut = new ProgressViewV2Response.DonutByDimension();

        List<ProgressViewV2Response.DimensionItem> items = new ArrayList<>();
        for (DashboardProgressViewV2QueryPort.DimensionAggregateRow row : rows) {
            BigDecimal potential = sumMonthly(monthlyConverted.get(row.getId()));
            ProgressViewV2Response.DimensionItem item = new ProgressViewV2Response.DimensionItem();
            item.setId(row.getId());
            item.setName(row.getName());
            item.setType(row.getType());
            item.setMeasureCount(row.getMeasureCount());
            item.setPotentialTotal(potential);
            item.setCountRatio(ratio(row.getMeasureCount(), filteredTotalCount));
            item.setAmountRatio(ratio(potential, filteredTotalPotential));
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
            long filteredTotalCount, BigDecimal filteredTotalPotential) {

        Map<String, DashboardProgressViewV2QueryPort.LevelAggregateRow> rowByLevel = new LinkedHashMap<>();
        for (DashboardProgressViewV2QueryPort.LevelAggregateRow row : rows) {
            rowByLevel.put(row.getLevelCode(), row);
        }

        ProgressViewV2Response.DonutByLevel donut = new ProgressViewV2Response.DonutByLevel();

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
            item.setCountRatio(ratio(count, filteredTotalCount));
            item.setAmountRatio(ratio(potential, filteredTotalPotential));
            items.add(item);
        }
        donut.setItems(items);
        return donut;
    }

    private ProgressViewV2Response.StackedMonthlyByDimension buildStackedByDimension(
            List<DashboardProgressViewV2QueryPort.DimensionAggregateRow> rows,
            List<DashboardProgressViewV2QueryPort.DimensionSnapshotRow> snapshotRows,
            Map<Long, BigDecimal> liveAnnualTotals,
            Set<Integer> snapshotMonths,
            int currentMonth,
            int liveMonth) {

        ProgressViewV2Response.StackedMonthlyByDimension result = new ProgressViewV2Response.StackedMonthlyByDimension();
        result.setMonths(MONTHS_1_TO_12);
        result.setCurrentMonth(currentMonth);

        // snapshot row 들을 capture month -> dimension id -> annual total 구조로 재집계한다.
        Map<Integer, Map<Long, BigDecimal>> snapshotTotalsByMonth = aggregateDimensionSnapshotAnnualTotals(snapshotRows);
        Map<Long, ProgressViewV2Response.DimensionSeries> seriesById = new LinkedHashMap<>();

        List<ProgressViewV2Response.DimensionSeries> series = new ArrayList<>();
        for (DashboardProgressViewV2QueryPort.DimensionAggregateRow row : rows) {
            ProgressViewV2Response.DimensionSeries s = new ProgressViewV2Response.DimensionSeries();
            s.setId(row.getId());
            s.setName(row.getName());
            s.setType(row.getType());
            s.setValues(zeroMonths());
            series.add(s);
            seriesById.put(row.getId(), s);
        }
        for (DashboardProgressViewV2QueryPort.DimensionSnapshotRow row : snapshotRows) {
            if (row.getId() == null || seriesById.containsKey(row.getId())) continue;
            ProgressViewV2Response.DimensionSeries s = new ProgressViewV2Response.DimensionSeries();
            s.setId(row.getId());
            s.setName(row.getName());
            s.setType(row.getType());
            s.setValues(zeroMonths());
            series.add(s);
            seriesById.put(row.getId(), s);
        }
        for (ProgressViewV2Response.DimensionSeries s : series) {
            for (int month = 1; month <= 12; month++) {
                BigDecimal value = BigDecimal.ZERO;
                // snapshot 이 있는 달은 snapshot annual total 을 우선 사용한다.
                if (snapshotMonths.contains(month)) {
                    value = snapshotTotalsByMonth
                            .getOrDefault(month, Map.of())
                            .getOrDefault(s.getId(), BigDecimal.ZERO);
                // snapshot 이 없는 달 중 live month 에만 현행화 annual total 을 채운다.
                } else if (month == liveMonth) {
                    value = liveAnnualTotals.getOrDefault(s.getId(), BigDecimal.ZERO);
                }
                s.getValues().set(month - 1, nz(value));
            }
        }
        series.sort(Comparator.comparing(
                ProgressViewV2Response.DimensionSeries::getName,
                Comparator.nullsLast(String::compareToIgnoreCase)));
        result.setSeries(series);
        return result;
    }

    private ProgressViewV2Response.StackedMonthlyByLevel buildStackedByLevel(
            List<DashboardProgressViewV2QueryPort.LevelSnapshotRow> snapshotRows,
            Map<String, BigDecimal> liveAnnualTotals,
            Set<Integer> snapshotMonths,
            int currentMonth,
            int liveMonth) {

        ProgressViewV2Response.StackedMonthlyByLevel result = new ProgressViewV2Response.StackedMonthlyByLevel();
        result.setMonths(MONTHS_1_TO_12);
        result.setCurrentMonth(currentMonth);

        Map<Integer, Map<String, BigDecimal>> snapshotTotalsByMonth = aggregateLevelSnapshotAnnualTotals(snapshotRows);

        List<ProgressViewV2Response.LevelSeries> series = new ArrayList<>();
        for (String levelCode : LEVEL_CODES) {
            ProgressViewV2Response.LevelSeries s = new ProgressViewV2Response.LevelSeries();
            s.setLevelCode(levelCode);
            s.setLevelName(levelName(levelCode));
            List<BigDecimal> values = zeroMonths();
            for (int month = 1; month <= 12; month++) {
                BigDecimal value = BigDecimal.ZERO;
                if (snapshotMonths.contains(month)) {
                    value = snapshotTotalsByMonth
                            .getOrDefault(month, Map.of())
                            .getOrDefault(levelCode, BigDecimal.ZERO);
                } else if (month == liveMonth) {
                    value = liveAnnualTotals.getOrDefault(levelCode, BigDecimal.ZERO);
                }
                values.set(month - 1, nz(value));
            }
            s.setValues(values);
            series.add(s);
        }
        result.setSeries(series);
        return result;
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

    private Map<Long, BigDecimal> aggregateDimensionAnnualConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewV2QueryPort.DimensionMonthlyRow> rows) {
        // 현행화 potential 월데이터를 dimension 기준 annual total 로 환산한다.
        Map<Long, BigDecimal> result = new HashMap<>();
        for (DashboardProgressViewV2QueryPort.DimensionMonthlyRow row : rows) {
            if (row.getId() == null) continue;
            BigDecimal converted = fx.sumConvertedMonthly(row.getCurrencyCode(), monthlyValues(row));
            result.merge(row.getId(), converted, BigDecimal::add);
        }
        return result;
    }

    private Map<String, BigDecimal> aggregateLevelAnnualConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardProgressViewV2QueryPort.LevelMonthlyRow> rows) {
        // 현행화 potential 월데이터를 level 기준 annual total 로 환산한다.
        Map<String, BigDecimal> result = new HashMap<>();
        for (DashboardProgressViewV2QueryPort.LevelMonthlyRow row : rows) {
            if (row.getLevelCode() == null) continue;
            BigDecimal converted = fx.sumConvertedMonthly(row.getCurrencyCode(), monthlyValues(row));
            result.merge(row.getLevelCode(), converted, BigDecimal::add);
        }
        return result;
    }

    private Map<Integer, Map<Long, BigDecimal>> aggregateDimensionSnapshotAnnualTotals(
            List<DashboardProgressViewV2QueryPort.DimensionSnapshotRow> rows) {
        // snapshot annual forecast row 를 capture month / dimension 기준 annual total 로 합산한다.
        Map<Integer, Map<Long, BigDecimal>> result = new HashMap<>();
        for (DashboardProgressViewV2QueryPort.DimensionSnapshotRow row : rows) {
            Integer captureMonth = parseMonth(row.getCaptureMonth());
            if (captureMonth == null || row.getId() == null) continue;
            BigDecimal total = sumMonthly(monthlyValues(row));
            result.computeIfAbsent(captureMonth, key -> new HashMap<>())
                    .merge(row.getId(), total, BigDecimal::add);
        }
        return result;
    }

    private Map<Integer, Map<String, BigDecimal>> aggregateLevelSnapshotAnnualTotals(
            List<DashboardProgressViewV2QueryPort.LevelSnapshotRow> rows) {
        // snapshot annual forecast row 를 capture month / level 기준 annual total 로 합산한다.
        Map<Integer, Map<String, BigDecimal>> result = new HashMap<>();
        for (DashboardProgressViewV2QueryPort.LevelSnapshotRow row : rows) {
            Integer captureMonth = parseMonth(row.getCaptureMonth());
            if (captureMonth == null || row.getLevelCode() == null) continue;
            BigDecimal total = sumMonthly(monthlyValues(row));
            result.computeIfAbsent(captureMonth, key -> new HashMap<>())
                    .merge(row.getLevelCode(), total, BigDecimal::add);
        }
        return result;
    }

    private Set<Integer> parseSnapshotMonths(List<String> captureMonths) {
        // DB 에 저장된 "01", "02" 같은 capture month 문자열을 숫자 month 로 변환한다.
        Set<Integer> result = new HashSet<>();
        for (String captureMonth : captureMonths) {
            Integer month = parseMonth(captureMonth);
            if (month != null) result.add(month);
        }
        return result;
    }

    private Integer parseMonth(String captureMonth) {
        if (captureMonth == null || captureMonth.isBlank()) return null;
        try {
            int month = Integer.parseInt(captureMonth);
            return month >= 1 && month <= 12 ? month : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private int resolveLiveMonth(int currentMonth, Set<Integer> snapshotMonths) {
        if (currentMonth <= 1) {
            return 1;
        }
        int previousMonth = currentMonth - 1;
        int liveMonth = snapshotMonths.contains(previousMonth) ? currentMonth : previousMonth;
        log.debug("[DashboardProgressViewV2] Resolved liveMonth: {} (currentMonth={}, hasPreviousSnapshot={})",
                liveMonth, currentMonth, snapshotMonths.contains(previousMonth));
        return liveMonth;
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

    private List<BigDecimal> monthlyValues(DashboardProgressViewV2QueryPort.DimensionSnapshotRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> monthlyValues(DashboardProgressViewV2QueryPort.LevelSnapshotRow row) {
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

    private record ActiveDimensionOption(
            Long id,
            String name,
            String type) {
    }

    private BigDecimal nz(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}
