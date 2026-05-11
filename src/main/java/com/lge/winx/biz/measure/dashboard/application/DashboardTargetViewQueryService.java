package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewMeasureListResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewPeriodType;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardTargetViewQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardTargetViewQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardTargetViewQueryService implements DashboardTargetViewQueryUseCase {

    private static final int DEFAULT_SIZE = 20;

    private final DashboardTargetViewQueryPort dashboardTargetViewQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public TargetViewResponse getTargetView(
            Long businessId,
            Integer year,
            CurrencyCode currency,
            String periodType) {
        // 1) 입력값 검증
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        // 2) 시간/연도/통화/주기 해석
        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        TargetViewPeriodType resolvedPeriodType = TargetViewPeriodType.from(periodType);
        List<Integer> periods = periods(resolvedPeriodType);
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, resolvedYear, requestedCurrency);

        // 3) 원천 데이터 로드: 활성 모듈, 모듈별 target, 모듈별 potential(월별/통화별)
        Map<Long, String> activeModules = dashboardTargetViewQueryPort.findActiveModuleNames(businessId);
        Map<Long, DashboardTargetViewQueryPort.ModuleMonthlyTargetRow> targetByModule =
                buildTargetByModule(businessId, resolvedYear);
        Map<Long, List<BigDecimal>> modulePotentialMonthly =
                buildModulePotentialMonthly(businessId, resolvedYear, fx);

        List<Map.Entry<Long, String>> orderedModules = new ArrayList<>(activeModules.entrySet());
        orderedModules.sort(Comparator.comparing(
                Map.Entry::getValue,
                Comparator.nullsLast(String::compareToIgnoreCase)));

        // 4) 모듈별 응답 조립 + 전체 합계 누적
        List<BigDecimal> totalTargetMonthly = zeroMonths();
        List<BigDecimal> totalPotentialMonthly = zeroMonths();
        TargetViewResponse.PotentialByModule potentialByModule = new TargetViewResponse.PotentialByModule();
        potentialByModule.setPeriods(periods);
        TargetViewResponse.PotentialTrendTable table = new TargetViewResponse.PotentialTrendTable();
        table.setPeriods(periods);
        List<TargetViewResponse.TableRow> moduleRows = new ArrayList<>();
        for (Map.Entry<Long, String> module : orderedModules) {
            Long moduleId = module.getKey();
            String moduleName = module.getValue();

            List<BigDecimal> targetMonthly = convertTargetMonthly(fx, targetByModule.get(moduleId));
            List<BigDecimal> potentialMonthly = modulePotentialMonthly.getOrDefault(moduleId, zeroMonths());
            addMonthly(totalTargetMonthly, targetMonthly);
            addMonthly(totalPotentialMonthly, potentialMonthly);

            List<BigDecimal> periodTarget = toPeriodValues(targetMonthly, resolvedPeriodType);
            List<BigDecimal> periodPotential = toPeriodValues(potentialMonthly, resolvedPeriodType);

            TargetViewResponse.ModuleItem moduleItem = new TargetViewResponse.ModuleItem();
            moduleItem.setModuleId(moduleId);
            moduleItem.setModuleName(moduleName);
            moduleItem.setPeriodTargetValues(periodTarget);
            moduleItem.setPeriodPotentialValues(periodPotential);
            moduleItem.setAnnualTarget(sum(targetMonthly));
            moduleItem.setAnnualPotential(sum(potentialMonthly));
            potentialByModule.getItems().add(moduleItem);

            TargetViewResponse.TableRow moduleRow = new TargetViewResponse.TableRow();
            moduleRow.setModuleId(moduleId);
            moduleRow.setModuleName(moduleName);
            moduleRow.setTargetValues(periodTarget);
            moduleRow.setPotentialValues(periodPotential);
            moduleRow.setDiffValues(diff(periodPotential, periodTarget));
            moduleRow.setAnnualTarget(moduleItem.getAnnualTarget());
            moduleRow.setAnnualPotential(moduleItem.getAnnualPotential());
            moduleRow.setAnnualDiff(moduleItem.getAnnualPotential().subtract(moduleItem.getAnnualTarget()));
            moduleRows.add(moduleRow);
        }
        table.setModuleRows(moduleRows);

        // 5) 전체 트렌드/전체 행 계산 (월 또는 분기)
        List<BigDecimal> totalTargetPeriod = toPeriodValues(totalTargetMonthly, resolvedPeriodType);
        List<BigDecimal> totalPotentialPeriod = toPeriodValues(totalPotentialMonthly, resolvedPeriodType);
        TargetViewResponse.PotentialTrend potentialTrend =
                buildPotentialTrend(periods, totalTargetPeriod, totalPotentialPeriod, totalTargetMonthly, totalPotentialMonthly);
        table.setTotalRow(buildTotalRow(totalTargetPeriod, totalPotentialPeriod, potentialTrend));

        // 6) scope/최종 응답 조립
        TargetViewResponse.Scope scope = new TargetViewResponse.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(resolvedYear);
        scope.setCurrency(requestedCurrency.getCode());
        scope.setPeriodType(resolvedPeriodType.name());

        TargetViewResponse response = new TargetViewResponse();
        response.setAsOf(now.toOffsetDateTime());
        response.setScope(scope);
        response.setPotentialTrend(potentialTrend);
        response.setPotentialByModule(potentialByModule);
        response.setPotentialTrendTable(table);

        log.info(
                "===> [DashboardTargetView] done. businessId={}, year={}, currency={}, periodType={}, moduleCount={}",
                businessId,
                resolvedYear,
                requestedCurrency.getCode(),
                resolvedPeriodType.name(),
                potentialByModule.getItems().size());
        return response;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public TargetViewMeasureListResponse getTargetViewMeasures(
            Long businessId,
            Integer year,
            CurrencyCode currency,
            String periodType,
            Integer periodNo,
            Long moduleId,
            String cursor,
            Integer size) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        TargetViewPeriodType resolvedPeriodType = TargetViewPeriodType.from(periodType);
        validatePeriodNo(resolvedPeriodType, periodNo);
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, resolvedYear, requestedCurrency);

        int pageSize = size == null ? DEFAULT_SIZE : size;
        if (pageSize < 1) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "size must be >= 1.");
        }
        int fromMonth;
        int toMonth;
        if (periodNo == null) {
            fromMonth = 1;
            toMonth = 12;
        } else if (resolvedPeriodType == TargetViewPeriodType.MONTH) {
            fromMonth = periodNo;
            toMonth = periodNo;
        } else {
            fromMonth = ((periodNo - 1) * 3 + 1);
            toMonth = (periodNo * 3);
        }
        DashboardTargetViewQueryPort.MeasureListSlice sliceQueryResult =
                dashboardTargetViewQueryPort.findTargetViewMeasureSlice(
                        businessId, resolvedYear, moduleId, fromMonth, toMonth, cursor, pageSize);
        Map<Long, String> ownerNameMap = userExistenceUseCase.findAllById(sliceQueryResult.getRows().stream()
                        .map(DashboardTargetViewQueryPort.MeasureListItemRow::getMeasureOwnerId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList()).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        List<TargetViewMeasureListResponse.Item> items = new ArrayList<>();
        for (int i = 0; i < sliceQueryResult.getRows().size(); i++) {
            DashboardTargetViewQueryPort.MeasureListItemRow row = sliceQueryResult.getRows().get(i);
            TargetViewMeasureListResponse.Item item = new TargetViewMeasureListResponse.Item();
            item.setNo(i + 1L);
            item.setNodeMeasureId(row.getNodeMeasureId());
            item.setTrackingId(row.getTrackingId());
            item.setName(row.getName());
            item.setMeasureOwnerId(row.getMeasureOwnerId());
            item.setMeasureOwnerName(row.getMeasureOwnerId() == null ? "-"
                    : ownerNameMap.getOrDefault(row.getMeasureOwnerId(), "-"));
            item.setIsSecure(row.getIsSecure());
            item.setMeasureStatusCode(row.getMeasureStatusCode());
            item.setMeasureStatusName(ComMeasureStatusCode.fromCode(row.getMeasureStatusCode()).getName());
            item.setPeriodPotential(convertPeriodPotential(fx, row, fromMonth, toMonth));
            items.add(item);
        }

        TargetViewMeasureListResponse.Scope scope = new TargetViewMeasureListResponse.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(resolvedYear);
        scope.setCurrency(requestedCurrency.getCode());
        scope.setPeriodType(resolvedPeriodType.name());
        scope.setPeriodNo(periodNo);
        scope.setModuleId(moduleId);

        TargetViewMeasureListResponse.SliceInfo sliceInfo = new TargetViewMeasureListResponse.SliceInfo();
        sliceInfo.setSize(pageSize);
        sliceInfo.setHasNext(sliceQueryResult.isHasNext());
        sliceInfo.setNextCursor(sliceQueryResult.getNextCursor());

        TargetViewMeasureListResponse response = new TargetViewMeasureListResponse();
        response.setAsOf(now.toOffsetDateTime());
        response.setScope(scope);
        response.setSlice(sliceInfo);
        response.setItems(items);
        return response;
    }

    private BigDecimal convertPeriodPotential(
            DashboardCurrencyConverter.RequestContext fx,
            DashboardTargetViewQueryPort.MeasureListItemRow row,
            int fromMonth,
            int toMonth) {
        BigDecimal total = BigDecimal.ZERO;
        for (int month = fromMonth; month <= toMonth; month++) {
            total = total.add(fx.convertAmountAtMonth(row.getCurrencyCode(), row.getAmountAt(month), month));
        }
        return total;
    }

    private Map<Long, DashboardTargetViewQueryPort.ModuleMonthlyTargetRow> buildTargetByModule(
            Long businessId,
            int year) {
        Map<Long, DashboardTargetViewQueryPort.ModuleMonthlyTargetRow> result = new HashMap<>();
        for (DashboardTargetViewQueryPort.ModuleMonthlyTargetRow row
                : dashboardTargetViewQueryPort.findModuleMonthlyTargets(businessId, year)) {
            if (row.getModuleId() != null) {
                result.put(row.getModuleId(), row);
            }
        }
        return result;
    }

    private Map<Long, List<BigDecimal>> buildModulePotentialMonthly(
            Long businessId,
            int year,
            DashboardCurrencyConverter.RequestContext fx) {
        Map<Long, List<BigDecimal>> result = new HashMap<>();
        for (DashboardTargetViewQueryPort.ModuleMonthlyPotentialRow row
                : dashboardTargetViewQueryPort.findSnapshotMonthlyPotentialByModule(businessId, year)) {
            if (row.getModuleId() == null) {
                continue;
            }
            List<BigDecimal> converted = fx.convertMonthly(row.getCurrencyCode(), toMonthlyList(row));
            result.computeIfAbsent(row.getModuleId(), key -> zeroMonths());
            addMonthly(result.get(row.getModuleId()), converted);
        }
        return result;
    }

    private TargetViewResponse.PotentialTrend buildPotentialTrend(
            List<Integer> periods,
            List<BigDecimal> targetSeries,
            List<BigDecimal> potentialSeries,
            List<BigDecimal> totalTargetMonthly,
            List<BigDecimal> totalPotentialMonthly) {
        TargetViewResponse.PotentialTrend potentialTrend = new TargetViewResponse.PotentialTrend();
        potentialTrend.setPeriods(periods);
        potentialTrend.setTargetSeries(targetSeries);
        potentialTrend.setPotentialSeries(potentialSeries);
        potentialTrend.setAnnualTarget(sum(totalTargetMonthly));
        potentialTrend.setAnnualPotential(sum(totalPotentialMonthly));
        return potentialTrend;
    }

    private TargetViewResponse.TableRow buildTotalRow(
            List<BigDecimal> targetValues,
            List<BigDecimal> potentialValues,
            TargetViewResponse.PotentialTrend potentialTrend) {
        TargetViewResponse.TableRow totalRow = new TargetViewResponse.TableRow();
        totalRow.setModuleName("Total");
        totalRow.setTargetValues(targetValues);
        totalRow.setPotentialValues(potentialValues);
        totalRow.setDiffValues(diff(potentialValues, targetValues));
        totalRow.setAnnualTarget(potentialTrend.getAnnualTarget());
        totalRow.setAnnualPotential(potentialTrend.getAnnualPotential());
        totalRow.setAnnualDiff(potentialTrend.getAnnualPotential().subtract(potentialTrend.getAnnualTarget()));
        return totalRow;
    }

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

    private void validatePeriodNo(TargetViewPeriodType periodType, Integer periodNo) {
        if (periodNo == null) {
            return;
        }
        int max = periodType == TargetViewPeriodType.MONTH ? 12 : 4;
        if (periodNo < 1 || periodNo > max) {
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    String.format("periodNo out of range. periodType=%s, periodNo=%d", periodType.name(), periodNo));
        }
    }

    private List<Integer> periods(TargetViewPeriodType periodType) {
        if (periodType == TargetViewPeriodType.MONTH) {
            return List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
        }
        return List.of(1, 2, 3, 4);
    }

    private List<BigDecimal> toPeriodValues(List<BigDecimal> monthlyValues, TargetViewPeriodType periodType) {
        if (periodType == TargetViewPeriodType.MONTH) {
            return new ArrayList<>(monthlyValues);
        }
        List<BigDecimal> quarter = new ArrayList<>(4);
        quarter.add(monthlyValues.get(0).add(monthlyValues.get(1)).add(monthlyValues.get(2)));
        quarter.add(monthlyValues.get(3).add(monthlyValues.get(4)).add(monthlyValues.get(5)));
        quarter.add(monthlyValues.get(6).add(monthlyValues.get(7)).add(monthlyValues.get(8)));
        quarter.add(monthlyValues.get(9).add(monthlyValues.get(10)).add(monthlyValues.get(11)));
        return quarter;
    }

    private List<BigDecimal> convertTargetMonthly(
            DashboardCurrencyConverter.RequestContext fx,
            DashboardTargetViewQueryPort.ModuleMonthlyTargetRow row) {
        if (row == null) {
            return zeroMonths();
        }
        return fx.convertMonthly(row.getCurrencyCode(), toMonthlyList(row));
    }

    private List<BigDecimal> toMonthlyList(DashboardTargetViewQueryPort.ModuleMonthlyTargetRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> toMonthlyList(DashboardTargetViewQueryPort.ModuleMonthlyPotentialRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> diff(List<BigDecimal> left, List<BigDecimal> right) {
        List<BigDecimal> result = new ArrayList<>(left.size());
        for (int i = 0; i < left.size(); i++) {
            result.add(nz(left.get(i)).subtract(nz(right.get(i))));
        }
        return result;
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

    private BigDecimal sum(List<BigDecimal> values) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal value : values) {
            total = total.add(nz(value));
        }
        return total;
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
