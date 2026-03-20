package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardScopeMeta;
import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardModuleTrendsQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardModuleTrendQueryPort;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardModuleTrendsQueryService implements DashboardModuleTrendsQueryUseCase {

    private static final int DEFAULT_MONTHS = 3;
    private static final int MAX_MONTHS = 12;

    private final DashboardModuleTrendQueryPort dashboardModuleTrendQueryPort;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public ModuleTrendsResponse getModuleTrends(Long businessId, Integer year, Integer months, CurrencyCode currency) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        int resolvedMonths = months == null ? DEFAULT_MONTHS : months;
        if (resolvedMonths < 1 || resolvedMonths > MAX_MONTHS) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "months must be between 1 and 12.");
        }

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, resolvedYear, requestedCurrency);
        List<String> monthWindow = resolveMonths(now, resolvedYear, resolvedMonths);
        log.info(
                "===> [DashboardModuleTrends] start. businessId={}, year={}, months={}, window={}",
                businessId, resolvedYear, resolvedMonths, monthWindow);

        // 활성화된 모듈 목록 조회
        Map<Long, String> activeModules = dashboardModuleTrendQueryPort.findActiveModuleNames(businessId);
        
        // 모듈 target 월별(KRW)
        Map<Long, DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow> moduleTargets = new HashMap<>();
        for (DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow row
                : dashboardModuleTrendQueryPort.findModuleMonthlyTargets(businessId, resolvedYear)) {
            moduleTargets.put(row.getModuleId(), row);
        }
        // 모듈 potential 월별(통화별)
        Map<Long, List<DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow>> monthlyPotentialByModule = new HashMap<>();
        for (DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow row
                : dashboardModuleTrendQueryPort.findSnapshotMonthlyPotentialByModule(businessId, resolvedYear)) {
            monthlyPotentialByModule.computeIfAbsent(row.getModuleId(), key -> new ArrayList<>()).add(row);
        }

        List<ModuleTrendsResponse.ModuleTrendItem> items = new ArrayList<>();
        for (Map.Entry<Long, String> moduleEntry : activeModules.entrySet()) {
            Long moduleId = moduleEntry.getKey();
            String moduleName = moduleEntry.getValue();

            ModuleTrendsResponse.ModuleTrendItem item = new ModuleTrendsResponse.ModuleTrendItem();
            item.setModuleId(moduleId);
            item.setModuleName(moduleName);
            DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow targetRow = moduleTargets.get(moduleId);
            item.setTarget(targetRow == null
                    ? BigDecimal.ZERO
                    : fx.sumConvertedMonthly(targetRow.getCurrencyCode(), monthlyValues(targetRow)));

            List<DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow> monthlyRows =
                    monthlyPotentialByModule.getOrDefault(moduleId, List.of());
            List<ModuleTrendsResponse.TrendPoint> trend = new ArrayList<>();
            for (String yearMonth : monthWindow) {
                int month = Integer.parseInt(yearMonth.substring(5, 7));
                ModuleTrendsResponse.TrendPoint point = new ModuleTrendsResponse.TrendPoint();
                point.setYearMonth(yearMonth);
                BigDecimal monthlyPotential = BigDecimal.ZERO;
                for (DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow row : monthlyRows) {
                    BigDecimal converted = fx.convertAmountAtMonth(
                            row.getCurrencyCode(),
                            amountByMonth(row, month),
                            month);
                    monthlyPotential = monthlyPotential.add(converted);
                }
                point.setPotential(monthlyPotential);
                trend.add(point);
            }
            item.setTrend(trend);
            items.add(item);
        }

        items.sort(Comparator.comparing(
                ModuleTrendsResponse.ModuleTrendItem::getModuleName,
                Comparator.nullsLast(String::compareToIgnoreCase)));

        ModuleTrendsResponse response = new ModuleTrendsResponse();
        response.setAsOf(now.toOffsetDateTime());
        response.setScope(DashboardScopeMeta.ofSnapshotOnly(businessId, resolvedYear, requestedCurrency.getCode()));
        response.setMonths(monthWindow);
        response.setItems(items);
        log.info(
                "===> [DashboardModuleTrends] done. businessId={}, year={}, months={}, moduleCount={}",
                businessId, resolvedYear, resolvedMonths, items.size());
        return response;
    }

    private List<String> resolveMonths(ZonedDateTime now, int year, int months) {
        int endMonth = now.getMonthValue();
        int startMonth = Math.max(1, endMonth - (months - 1));
        List<String> result = new ArrayList<>();
        for (int month = startMonth; month <= endMonth; month++) {
            result.add(String.format("%04d-%02d", year, month));
        }
        return result;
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

    private BigDecimal amountByMonth(DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow row, int month) {
        return switch (month) {
            case 1 -> nz(row.getAmountJan());
            case 2 -> nz(row.getAmountFeb());
            case 3 -> nz(row.getAmountMar());
            case 4 -> nz(row.getAmountApr());
            case 5 -> nz(row.getAmountMay());
            case 6 -> nz(row.getAmountJun());
            case 7 -> nz(row.getAmountJul());
            case 8 -> nz(row.getAmountAug());
            case 9 -> nz(row.getAmountSep());
            case 10 -> nz(row.getAmountOct());
            case 11 -> nz(row.getAmountNov());
            case 12 -> nz(row.getAmountDec());
            default -> BigDecimal.ZERO;
        };
    }

    private List<BigDecimal> monthlyValues(DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow row) {
        return List.of(
                row.getAmountJan(), row.getAmountFeb(), row.getAmountMar(), row.getAmountApr(),
                row.getAmountMay(), row.getAmountJun(), row.getAmountJul(), row.getAmountAug(),
                row.getAmountSep(), row.getAmountOct(), row.getAmountNov(), row.getAmountDec());
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
