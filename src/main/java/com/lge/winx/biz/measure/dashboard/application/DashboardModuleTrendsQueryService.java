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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
public class DashboardModuleTrendsQueryService implements DashboardModuleTrendsQueryUseCase {

    private static final int DEFAULT_MONTHS = 3;

    private final DashboardModuleTrendQueryPort dashboardModuleTrendQueryPort;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public ModuleTrendsResponse getModuleTrends(Long businessId, Integer year, Integer months, CurrencyCode currency) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        int resolvedMonths = DEFAULT_MONTHS;

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, resolvedYear, requestedCurrency);
        // snapshot 존재 여부를 기준으로 live month를 결정한다.
        // live month 규칙:
        // - 이전달 snapshot 이 있으면 현재달을 live 로 사용
        // - 이전달 snapshot 이 없으면 이전달을 live 로 사용
        Set<Integer> snapshotMonths = parseSnapshotMonths(
                dashboardModuleTrendQueryPort.findSnapshotCaptureMonths(businessId, resolvedYear, requestedCurrency));
        log.debug("===> [DashboardModuleTrends] Snapshot months found: {}", snapshotMonths);
        int liveMonth = resolveLiveMonth(now.getMonthValue(), snapshotMonths);
        // 노출 막대는 live month 기준 최근 3개월이며, 앞의 2개는 snapshot, 마지막 1개는 live를 사용한다.
        List<String> monthWindow = resolveMonths(resolvedYear, liveMonth, resolvedMonths);
        List<String> snapshotCaptureMonths = resolveSnapshotCaptureMonths(monthWindow, liveMonth);
        log.debug("===> [DashboardModuleTrends] Resolved liveMonth: {} (currentMonth={}, hasPreviousSnapshot={})",
                liveMonth, now.getMonthValue(), snapshotMonths.contains(now.getMonthValue() - 1));
        log.info(
                "===> [DashboardModuleTrends] start. businessId={}, year={}, months={}, liveMonth={}, window={}",
                businessId, resolvedYear, resolvedMonths, liveMonth, monthWindow);

        // 활성화된 모듈 목록 조회
        // 응답에 포함할 활성 모듈 목록
        Map<Long, String> activeModules = dashboardModuleTrendQueryPort.findActiveModuleNames(businessId);
        
        // 모듈 target 월별(KRW)
        // 모듈 target은 월데이터로 조회한 뒤 서비스에서 연간 합계로 사용한다.
        Map<Long, DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow> moduleTargets = new HashMap<>();
        for (DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow row
                : dashboardModuleTrendQueryPort.findModuleMonthlyTargets(businessId, resolvedYear)) {
            moduleTargets.put(row.getModuleId(), row);
        }
        // 모듈 potential 월별(통화별)
        // live 데이터는 measure_potential_detail 월데이터를 모듈/통화 기준으로 가져온다.
        Map<Long, List<DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow>> monthlyPotentialByModule = new HashMap<>();
        for (DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow row
                : dashboardModuleTrendQueryPort.findLiveMonthlyPotentialByModule(businessId, resolvedYear)) {
            monthlyPotentialByModule.computeIfAbsent(row.getModuleId(), key -> new ArrayList<>()).add(row);
        }
        // snapshot 데이터는 measure_annual_forecast의 캡처 월별 annual total 원본이다.
        Map<Integer, Map<Long, DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow>> snapshotByMonthAndModule = new HashMap<>();
        for (DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow row
                : dashboardModuleTrendQueryPort.findSnapshotAnnualByModule(
                        businessId, resolvedYear, requestedCurrency, snapshotCaptureMonths)) {
            Integer captureMonth = parseMonth(row.getCaptureMonth());
            if (captureMonth == null || row.getModuleId() == null) {
                continue;
            }
            snapshotByMonthAndModule
                    .computeIfAbsent(captureMonth, key -> new HashMap<>())
                    .put(row.getModuleId(), row);
        }
        log.debug("[DashboardModuleTrends] Module data sizes: activeModules={}, liveModules={}, snapshotMonths={}, snapshotModuleCountsByMonth={}",
                activeModules.size(),
                monthlyPotentialByModule.size(),
                snapshotByMonthAndModule.size(),
                snapshotModuleCountsByMonth(snapshotByMonthAndModule));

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
                if (month == liveMonth) {
                    // live는 요청 통화 기준으로 월별 환산 후, 해당 막대의 월까지 ACT / 이후는 FC로 분리한다.
                    List<BigDecimal> liveMonthlyTotals = aggregateLiveMonthlyTotals(fx, monthlyRows);
                    point.setActual(sumMonthlyRange(liveMonthlyTotals, 1, month));
                    point.setForecast(sumMonthlyRange(liveMonthlyTotals, month + 1, 12));
                } else {
                    // snapshot은 저장된 annual total을 그대로 사용하고 같은 기준으로 ACT / FC를 나눈다.
                    DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow snapshotRow =
                            snapshotByMonthAndModule.getOrDefault(month, Map.of()).get(moduleId);
                    List<BigDecimal> snapshotMonthlyTotals = snapshotRow == null ? zeroMonths() : monthlyValues(snapshotRow);
                    point.setActual(sumMonthlyRange(snapshotMonthlyTotals, 1, month));
                    point.setForecast(sumMonthlyRange(snapshotMonthlyTotals, month + 1, 12));
                }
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

    private List<String> resolveMonths(int year, int endMonth, int months) {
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

    private List<BigDecimal> aggregateLiveMonthlyTotals(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow> rows) {
        // live row는 통화가 섞여 있을 수 있어 요청 통화로 월별 환산 후 모듈 단위로 다시 합친다.
        List<BigDecimal> totals = zeroMonths();
        for (DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow row : rows) {
            List<BigDecimal> converted = fx.convertMonthly(row.getCurrencyCode(), monthlyValues(row));
            addMonthly(totals, converted);
        }
        return totals;
    }

    private List<BigDecimal> monthlyValues(DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow row) {
        return List.of(
                row.getAmountJan(), row.getAmountFeb(), row.getAmountMar(), row.getAmountApr(),
                row.getAmountMay(), row.getAmountJun(), row.getAmountJul(), row.getAmountAug(),
                row.getAmountSep(), row.getAmountOct(), row.getAmountNov(), row.getAmountDec());
    }

    private List<BigDecimal> monthlyValues(DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private List<BigDecimal> monthlyValues(DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow row) {
        return List.of(
                nz(row.getAmountJan()), nz(row.getAmountFeb()), nz(row.getAmountMar()), nz(row.getAmountApr()),
                nz(row.getAmountMay()), nz(row.getAmountJun()), nz(row.getAmountJul()), nz(row.getAmountAug()),
                nz(row.getAmountSep()), nz(row.getAmountOct()), nz(row.getAmountNov()), nz(row.getAmountDec()));
    }

    private BigDecimal sumMonthlyRange(List<BigDecimal> monthlyValues, int startMonth, int endMonth) {
        // annual total을 막대 기준 월로 잘라 ACT / FC 구간 합계로 만든다.
        if (monthlyValues == null || startMonth > endMonth) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        int from = Math.max(1, startMonth);
        int to = Math.min(12, endMonth);
        for (int month = from; month <= to; month++) {
            total = total.add(nz(monthlyValues.get(month - 1)));
        }
        return total;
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

    private Set<Integer> parseSnapshotMonths(List<String> captureMonths) {
        Set<Integer> result = new HashSet<>();
        for (String captureMonth : captureMonths) {
            Integer month = parseMonth(captureMonth);
            if (month != null) {
                result.add(month);
            }
        }
        return result;
    }

    private Integer parseMonth(String captureMonth) {
        if (captureMonth == null || captureMonth.isBlank()) {
            return null;
        }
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
        return snapshotMonths.contains(previousMonth) ? currentMonth : previousMonth;
    }

    private List<String> resolveSnapshotCaptureMonths(List<String> monthWindow, int liveMonth) {
        List<String> result = new ArrayList<>();
        for (String yearMonth : monthWindow) {
            int month = Integer.parseInt(yearMonth.substring(5, 7));
            if (month != liveMonth) {
                result.add(String.format("%02d", month));
            }
        }
        return result;
    }

    private Map<Integer, Integer> snapshotModuleCountsByMonth(
            Map<Integer, Map<Long, DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow>> snapshotByMonthAndModule) {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, Map<Long, DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow>> entry
                : snapshotByMonthAndModule.entrySet()) {
            result.put(entry.getKey(), entry.getValue().size());
        }
        return result;
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
