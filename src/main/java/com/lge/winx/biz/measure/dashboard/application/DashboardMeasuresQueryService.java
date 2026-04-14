package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.DashboardScopeMeta;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalCountForApproverUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardMeasuresQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardMeasureQueryPort;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringTotalStatusResponse;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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
public class DashboardMeasuresQueryService implements DashboardMeasuresQueryUseCase {

    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL1.getCode(),
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode());
    private static final Long DELETED_MODULE_ID = -1L;
    private static final String DELETED_MODULE_NAME = "Deleted Module";

    private final DashboardMeasureQueryPort dashboardMeasureQueryPort;
    private final MeasureApprovalCountForApproverUseCase measureApprovalCountForApproverUseCase;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;
    private final SubmissionMonitoringQueryUseCase submissionMonitoringQueryUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public DashboardMeasuresResponse getCommonMeasures(Long businessId, Integer year, CurrencyCode currency) {
        validateBusinessId(businessId);

        QueryContext context = buildQueryContext(year);
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        Long currentUserId = resolveUserId();
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, context.resolvedYear, requestedCurrency);

        log.info(
                "===> [DashboardCommon] start. businessId={}, year={}, currentMonth={}, currentUserId={}",
                businessId, context.resolvedYear, context.now.getMonthValue(), currentUserId);

        CurrentAggregate current = loadCurrentAggregate(businessId, context.resolvedYear, fx);
        MomDeltaResult momDelta = loadMomDelta(businessId, context, current);

        DashboardMeasuresResponse response = new DashboardMeasuresResponse();
        response.setAsOf(context.now.toOffsetDateTime());
        response.setScope(DashboardScopeMeta.ofCommon(
                businessId, context.resolvedYear, requestedCurrency.getCode(), context.now));
        response.setTotalPotentialActFc(
                buildTotalPotential(current.totalPotential, current.targetTotal, current.totalPotential.subtract(current.targetTotal)));
        response.setTotalMeasures(buildTotalMeasures(current.totalMeasures, momDelta.totalDelta));
        response.setLevelDonut(buildLevelDonut(current.totalMeasures, current.levelCounts, momDelta.levelDelta));
        response.setModuleDonut(buildModuleDonut(current.totalMeasures, current.moduleCounts, current.moduleNames, momDelta.moduleDelta));
        response.setMyMeasures(buildMyMeasures(businessId, context.resolvedYear, currentUserId, fx));
        response.setMyApprovals(buildMyApprovals(businessId, context.resolvedYear));
        response.setMonthlyUpdateSubmission(buildMonthlyUpdateSubmission(businessId));

        log.info(
                "===> [DashboardCommon] done. businessId={}, year={}, totalMeasures={}, momDelta={}, moduleCount={}",
                businessId, context.resolvedYear, current.totalMeasures, momDelta.totalDelta, response.getModuleDonut().getItems().size());
        return response;
    }

    private void validateBusinessId(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }
    }

    /**
     * 조회 기준 시간 컨텍스트를 계산한다.
     * year가 null이면 AppClock 타임존 기준 현재 연도를 사용한다.
     */
    private QueryContext buildQueryContext(Integer year) {
        LocalDateTime nowDateTime = AppClock.nowDateTime();
        ZonedDateTime now = nowDateTime.atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        return new QueryContext(now, resolvedYear);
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

    private Long resolveUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    /**
     * 스냅샷 기준 집계를 조회한다.
     * 대상 위젯:
     * - Total Potential Act/FC (totalPotentialActFc)
     * - Total Measures 현재값 (totalMeasures.total)
     * - 레벨 도넛 현재 분포 (levelDonut.items[].count)
     * - 모듈 도넛 현재 분포 (moduleDonut.items[].count)
     * - My Measures 현재값 (myMeasures)
     */
    private CurrentAggregate loadCurrentAggregate(
            Long businessId, int year, DashboardCurrencyConverter.RequestContext fx) {
        BigDecimal totalPotential = sumConverted(
                fx, dashboardMeasureQueryPort.findSnapshotPotentialByCurrency(businessId, year));
        BigDecimal targetTotal = sumConverted(
                fx, dashboardMeasureQueryPort.findModuleTargetMonthlyTotal(businessId, year));
        long totalMeasures = dashboardMeasureQueryPort.countSnapshotMeasures(businessId, year);

        Map<String, Long> levelCounts = toLevelMap(dashboardMeasureQueryPort.findSnapshotLevelCounts(businessId, year));

        List<DashboardMeasureQueryPort.ModuleCountRow> moduleSnapshotRows =
                dashboardMeasureQueryPort.findSnapshotModuleCounts(businessId, year);
        Map<Long, Long> moduleCounts = new HashMap<>();
        Map<Long, String> moduleNames = new HashMap<>(
                Objects.requireNonNullElse(dashboardMeasureQueryPort.findActiveModuleNames(businessId), Map.of()));
        for (DashboardMeasureQueryPort.ModuleCountRow row : moduleSnapshotRows) {
            if (row.getModuleId() == null) {
                continue;
            }
            moduleCounts.put(row.getModuleId(), row.getCount());
        }

        log.debug(
                "===> [DashboardCommon] current aggregate loaded. businessId={}, year={}, totalMeasures={}, levelKeys={}, moduleCountSize={}, moduleNameSize={}",
                businessId, year, totalMeasures, levelCounts.keySet(), moduleCounts.size(), moduleNames.size());

        return new CurrentAggregate(
                totalPotential, targetTotal, totalMeasures, levelCounts, moduleCounts, moduleNames);
    }

    /**
     * 전월 대비(MoM) 증감을 계산한다.
     * 대상 위젯:
     * - Total Measures 증감 (totalMeasures.momDelta)
     * - 레벨 도넛 level별 증감 (levelDonut.items[].momDelta)
     * - 모듈 도넛 module별 증감 (moduleDonut.items[].momDelta)
     */
    private MomDeltaResult loadMomDelta(Long businessId, QueryContext context, CurrentAggregate current) {
        // 비교 기준 월은 module trends 와 동일하게 snapshot 존재 월 목록을 먼저 확인한 뒤 결정한다.
        Set<Integer> forecastCaptureMonths = parseForecastCaptureMonths(
                dashboardMeasureQueryPort.findForecastCaptureMonths(businessId, context.resolvedYear));
        int liveMonth = resolveLiveMonth(context.now.getMonthValue(), forecastCaptureMonths);
        int comparisonMonth = liveMonth - 1;
        boolean hasComparisonSnapshot = comparisonMonth >= 1 && forecastCaptureMonths.contains(comparisonMonth);

        log.debug(
                "===> [DashboardCommon] mom comparison resolved. businessId={}, year={}, snapshotMonths={}, liveMonth={}, comparisonMonth={}, hasComparisonSnapshot={}",
                businessId, context.resolvedYear, forecastCaptureMonths, liveMonth, comparisonMonth, hasComparisonSnapshot);

        if (!hasComparisonSnapshot) {
            // 비교할 전월 snapshot 이 없으면 MoM 은 계산할 기준이 없으므로 0으로 처리한다.
            log.debug(
                    "===> [DashboardCommon] no comparison snapshot. businessId={}, year={}, comparisonMonth={}",
                    businessId, context.resolvedYear, comparisonMonth);
            return MomDeltaResult.zero();
        }

        PreviousSnapshotAggregate previous =
                loadPreviousSnapshotAggregate(businessId, context.resolvedYear, comparisonMonth);
        log.debug(
                "===> [DashboardCommon] previous snapshot aggregate loaded. businessId={}, year={}, comparisonMonth={}, totalMeasures={}, levelSize={}, moduleSize={}",
                businessId, context.resolvedYear, comparisonMonth, previous.totalMeasures, previous.levelCounts.size(), previous.moduleCounts.size());

        return calculateMomDelta(current, previous);
    }

    private PreviousSnapshotAggregate loadPreviousSnapshotAggregate(Long businessId, int year, int comparisonMonth) {
        Map<String, Long> levelCounts = new HashMap<>();
        Map<Long, Long> moduleCounts = new HashMap<>();

        List<DashboardMeasureQueryPort.ForecastMeasureSnapshotRow> rows =
                dashboardMeasureQueryPort.findForecastMeasureSnapshotRows(businessId, year, comparisonMonth);
        for (DashboardMeasureQueryPort.ForecastMeasureSnapshotRow row : rows) {
            if (isLevelCode(row.getLevelCode())) {
                levelCounts.merge(row.getLevelCode(), 1L, Long::sum);
            }
            if (row.getModuleId() != null) {
                moduleCounts.merge(row.getModuleId(), 1L, Long::sum);
            }
        }

        return new PreviousSnapshotAggregate(rows.size(), levelCounts, moduleCounts);
    }

    private MomDeltaResult calculateMomDelta(CurrentAggregate current, PreviousSnapshotAggregate previous) {
        long totalDelta = current.totalMeasures - previous.totalMeasures;
        Map<String, Long> levelDelta = new HashMap<>();
        for (String levelCode : LEVEL_CODES) {
            levelDelta.put(
                    levelCode,
                    current.levelCounts.getOrDefault(levelCode, 0L) - previous.levelCounts.getOrDefault(levelCode, 0L));
        }

        Map<Long, Long> moduleDelta = new HashMap<>();
        long deletedModuleDelta = 0L;
        for (Long moduleId : current.moduleNames.keySet()) {
            moduleDelta.put(
                    moduleId,
                    current.moduleCounts.getOrDefault(moduleId, 0L) - previous.moduleCounts.getOrDefault(moduleId, 0L));
        }
        for (Map.Entry<Long, Long> entry : previous.moduleCounts.entrySet()) {
            Long moduleId = entry.getKey();
            if (current.moduleNames.containsKey(moduleId)) {
                continue;
            }
            // 이전 snapshot 에만 있고 현재 활성 모듈 목록에는 없는 값은 하나의 Deleted Module 버킷으로 모은다.
            deletedModuleDelta -= entry.getValue();
        }
        if (deletedModuleDelta != 0L) {
            moduleDelta.put(DELETED_MODULE_ID, deletedModuleDelta);
            log.debug("===> [DashboardCommon] deleted module delta aggregated. delta={}", deletedModuleDelta);
        }

        return new MomDeltaResult(totalDelta, levelDelta, moduleDelta);
    }

    private DashboardMeasuresResponse.TotalPotentialActFc buildTotalPotential(
            BigDecimal totalPotential, BigDecimal targetTotal, BigDecimal deltaToTarget) {
        DashboardMeasuresResponse.TotalPotentialActFc dto = new DashboardMeasuresResponse.TotalPotentialActFc();
        dto.setTotalPotential(totalPotential);
        dto.setTargetTotal(targetTotal);
        dto.setDeltaToTarget(deltaToTarget);
        dto.setDeltaDirection(deltaToTarget.signum() > 0 ? "UP" : deltaToTarget.signum() < 0 ? "DOWN" : "FLAT");
        return dto;
    }

    private DashboardMeasuresResponse.TotalMeasures buildTotalMeasures(long total, long momDelta) {
        DashboardMeasuresResponse.TotalMeasures dto = new DashboardMeasuresResponse.TotalMeasures();
        dto.setTotal(total);
        dto.setMomDelta(momDelta);
        return dto;
    }

    private DashboardMeasuresResponse.LevelDonut buildLevelDonut(
            long total,
            Map<String, Long> levelSnapshot,
            Map<String, Long> levelDelta) {
        DashboardMeasuresResponse.LevelDonut dto = new DashboardMeasuresResponse.LevelDonut();
        dto.setTotal(total);

        List<DashboardMeasuresResponse.LevelItem> items = new ArrayList<>();
        for (String levelCode : LEVEL_CODES) {
            DashboardMeasuresResponse.LevelItem item = new DashboardMeasuresResponse.LevelItem();
            item.setLevelCode(levelCode);
            item.setCount(levelSnapshot.getOrDefault(levelCode, 0L));
            item.setMomDelta(levelDelta.getOrDefault(levelCode, 0L));
            items.add(item);
        }
        dto.setItems(items);
        return dto;
    }

    private DashboardMeasuresResponse.ModuleDonut buildModuleDonut(
            long total,
            Map<Long, Long> moduleSnapshot,
            Map<Long, String> moduleNames,
            Map<Long, Long> moduleDelta) {
        DashboardMeasuresResponse.ModuleDonut dto = new DashboardMeasuresResponse.ModuleDonut();
        dto.setTotal(total);

        Map<Long, String> names = new HashMap<>(moduleNames);
        if (moduleDelta.getOrDefault(DELETED_MODULE_ID, 0L) != 0L) {
            names.put(DELETED_MODULE_ID, DELETED_MODULE_NAME);
        }

        List<DashboardMeasuresResponse.ModuleItem> items = names.entrySet().stream()
                .map(entry -> {
                    Long moduleId = entry.getKey();
                    DashboardMeasuresResponse.ModuleItem item = new DashboardMeasuresResponse.ModuleItem();
                    item.setModuleId(moduleId);
                    item.setModuleName(entry.getValue());
                    item.setCount(moduleSnapshot.getOrDefault(moduleId, 0L));
                    item.setMomDelta(moduleDelta.getOrDefault(moduleId, 0L));
                    return item;
                })
                .sorted(Comparator.comparing(
                        DashboardMeasuresResponse.ModuleItem::getModuleName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();

        dto.setItems(items);
        return dto;
    }

    private DashboardMeasuresResponse.MyMeasures buildMyMeasures(
            Long businessId, int year, Long currentUserId, DashboardCurrencyConverter.RequestContext fx) {
        DashboardMeasuresResponse.MyMeasures dto = new DashboardMeasuresResponse.MyMeasures();
        dto.setOwnerUserId(currentUserId);
        dto.setMyMeasureCount(dashboardMeasureQueryPort.countSnapshotMeasuresByOwner(businessId, year, currentUserId));
        dto.setMyAnnualPotential(sumConverted(
                fx, dashboardMeasureQueryPort.findSnapshotPotentialByOwnerAndCurrency(businessId, year, currentUserId)));
        return dto;
    }

    private BigDecimal sumConverted(
            DashboardCurrencyConverter.RequestContext fx,
            List<DashboardMeasureQueryPort.CurrencyMonthlyAmountRow> rows) {
        BigDecimal total = BigDecimal.ZERO;
        for (DashboardMeasureQueryPort.CurrencyMonthlyAmountRow row : rows) {
            total = total.add(fx.sumConvertedMonthly(row.getCurrencyCode(), toMonthlyList(row)));
        }
        return total;
    }

    private List<BigDecimal> toMonthlyList(DashboardMeasureQueryPort.CurrencyMonthlyAmountRow row) {
        return List.of(
                row.getAmountJan(), row.getAmountFeb(), row.getAmountMar(), row.getAmountApr(),
                row.getAmountMay(), row.getAmountJun(), row.getAmountJul(), row.getAmountAug(),
                row.getAmountSep(), row.getAmountOct(), row.getAmountNov(), row.getAmountDec());
    }

    private DashboardMeasuresResponse.MyApprovals buildMyApprovals(Long businessId, int year) {
        DashboardMeasuresResponse.MyApprovals dto = new DashboardMeasuresResponse.MyApprovals();
        dto.setMyApprovalCount(measureApprovalCountForApproverUseCase.myApprovalCount(businessId, year));
        return dto;
    }

    private DashboardMeasuresResponse.MonthlyUpdateSubmission buildMonthlyUpdateSubmission(Long businessId) {
        DashboardMeasuresResponse.MonthlyUpdateSubmission dto = new DashboardMeasuresResponse.MonthlyUpdateSubmission();
        SubmissionMonitoringTotalStatusResponse total = submissionMonitoringQueryUseCase.getTotalSubmissionStatus(businessId);

        dto.setTotalCount(total.getRequiredSubmissionCount());
        dto.setSubmittedCount(total.getSubmittedCount());
        dto.setSubmissionRate(total.getSubmissionRateValue());
        return dto;
    }

    private Map<String, Long> toLevelMap(List<DashboardMeasureQueryPort.LevelCountRow> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (DashboardMeasureQueryPort.LevelCountRow row : rows) {
            result.put(row.getLevelCode(), row.getCount());
        }
        return result;
    }

    private Set<Integer> parseForecastCaptureMonths(List<String> captureMonths) {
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

    private int resolveLiveMonth(int currentMonth, Set<Integer> forecastCaptureMonths) {
        if (currentMonth <= 1) {
            return 1;
        }
        int previousMonth = currentMonth - 1;
        return forecastCaptureMonths.contains(previousMonth) ? currentMonth : previousMonth;
    }

    private boolean isLevelCode(String levelCode) {
        return LEVEL_CODES.contains(levelCode);
    }

    private static class QueryContext {
        private final ZonedDateTime now;
        private final int resolvedYear;

        private QueryContext(ZonedDateTime now, int resolvedYear) {
            this.now = now;
            this.resolvedYear = resolvedYear;
        }
    }

    private static class CurrentAggregate {
        private final BigDecimal totalPotential;
        private final BigDecimal targetTotal;
        private final long totalMeasures;
        private final Map<String, Long> levelCounts;
        private final Map<Long, Long> moduleCounts;
        private final Map<Long, String> moduleNames;

        private CurrentAggregate(
                BigDecimal totalPotential,
                BigDecimal targetTotal,
                long totalMeasures,
                Map<String, Long> levelCounts,
                Map<Long, Long> moduleCounts,
                Map<Long, String> moduleNames) {
            this.totalPotential = totalPotential;
            this.targetTotal = targetTotal;
            this.totalMeasures = totalMeasures;
            this.levelCounts = levelCounts;
            this.moduleCounts = moduleCounts;
            this.moduleNames = moduleNames;
        }
    }

    private static class PreviousSnapshotAggregate {
        private final long totalMeasures;
        private final Map<String, Long> levelCounts;
        private final Map<Long, Long> moduleCounts;

        private PreviousSnapshotAggregate(long totalMeasures, Map<String, Long> levelCounts, Map<Long, Long> moduleCounts) {
            this.totalMeasures = totalMeasures;
            this.levelCounts = levelCounts;
            this.moduleCounts = moduleCounts;
        }
    }

    private static class MomDeltaResult {
        private final long totalDelta;
        private final Map<String, Long> levelDelta;
        private final Map<Long, Long> moduleDelta;

        private MomDeltaResult(long totalDelta, Map<String, Long> levelDelta, Map<Long, Long> moduleDelta) {
            this.totalDelta = totalDelta;
            this.levelDelta = levelDelta;
            this.moduleDelta = moduleDelta;
        }

        private static MomDeltaResult zero() {
            return new MomDeltaResult(0L, Map.of(), Map.of());
        }
    }
}
