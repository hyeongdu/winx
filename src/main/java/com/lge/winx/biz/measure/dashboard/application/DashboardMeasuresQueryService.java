package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.DashboardScopeMeta;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalCountForApproverUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardMeasuresQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private final DashboardMeasureQueryPort dashboardMeasureQueryPort;
    private final MeasureApprovalCountForApproverUseCase measureApprovalCountForApproverUseCase;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    public DashboardMeasuresResponse getCommonMeasures(Long businessId, Integer year, CurrencyCode currency) {
        validateBusinessId(businessId);

        QueryContext context = buildQueryContext(year);
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;
        Long currentUserId = resolveUserId();
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, context.resolvedYear, requestedCurrency);

        log.info(
                "===> [DashboardCommon] start. businessId={}, year={}, monthWindow={}~{}, currentUserId={}",
                businessId, context.resolvedYear, context.monthStart, context.nextMonthStart, currentUserId);

        SnapshotAggregate snapshot = loadSnapshotAggregate(businessId, context.resolvedYear, fx);
        MomDeltaResult momDelta = loadMomDelta(businessId, context);

        DashboardMeasuresResponse response = new DashboardMeasuresResponse();
        response.setAsOf(context.now.toOffsetDateTime());
        response.setScope(DashboardScopeMeta.ofCommon(
                businessId, context.resolvedYear, requestedCurrency.getCode(), context.now));
        response.setTotalPotentialActFc(
                buildTotalPotential(snapshot.totalPotential, snapshot.targetTotal, snapshot.totalPotential.subtract(snapshot.targetTotal)));
        response.setTotalMeasures(buildTotalMeasures(snapshot.totalMeasures, momDelta.totalDelta));
        response.setLevelDonut(buildLevelDonut(snapshot.totalMeasures, snapshot.levelSnapshot, momDelta.levelDelta));
        response.setModuleDonut(buildModuleDonut(snapshot.totalMeasures, snapshot.moduleSnapshot, snapshot.moduleNames, momDelta.moduleDelta));
        response.setMyMeasures(buildMyMeasures(businessId, context.resolvedYear, currentUserId, fx));
        response.setMyApprovals(buildMyApprovals(businessId, context.resolvedYear));
        response.setMonthlyUpdateSubmission(
                buildMonthlyUpdateSubmission(
                        businessId,
                        context.resolvedYear,
                        context.now.getMonthValue(),
                        snapshot.totalMeasures));

        log.info(
                "===> [DashboardCommon] done. businessId={}, year={}, totalMeasures={}, momDelta={}, moduleCount={}",
                businessId, context.resolvedYear, snapshot.totalMeasures, momDelta.totalDelta, response.getModuleDonut().getItems().size());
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
        LocalDateTime monthStart = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        LocalDateTime nextMonthStart = monthStart.plusMonths(1);
        return new QueryContext(now, resolvedYear, monthStart, nextMonthStart);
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
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "User not found in context.");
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
    private SnapshotAggregate loadSnapshotAggregate(
            Long businessId, int year, DashboardCurrencyConverter.RequestContext fx) {
        BigDecimal totalPotential = sumConverted(
                fx, dashboardMeasureQueryPort.findSnapshotPotentialByCurrency(businessId, year));
        BigDecimal targetTotal = fx.sumConvertedMonthly("KRW", toMonthlyList(
                dashboardMeasureQueryPort.findModuleTargetMonthlyTotal(businessId, year)));
        long totalMeasures = dashboardMeasureQueryPort.countSnapshotMeasures(businessId, year);

        Map<String, Long> levelSnapshot = toLevelMap(dashboardMeasureQueryPort.findSnapshotLevelCounts(businessId, year));

        List<DashboardMeasureQueryPort.ModuleCountRow> moduleSnapshotRows =
                dashboardMeasureQueryPort.findSnapshotModuleCounts(businessId, year);
        Map<Long, Long> moduleSnapshot = new HashMap<>();
        Map<Long, String> moduleNames = new HashMap<>();
        for (DashboardMeasureQueryPort.ModuleCountRow row : moduleSnapshotRows) {
            if (row.getModuleId() == null) {
                continue;
            }
            moduleSnapshot.put(row.getModuleId(), row.getCount());
            moduleNames.put(row.getModuleId(), row.getModuleName());
        }

        log.debug(
                "===> [DashboardCommon] snapshot loaded. businessId={}, year={}, totalMeasures={}, levelKeys={}, moduleKeys={}",
                businessId, year, totalMeasures, levelSnapshot.keySet(), moduleSnapshot.keySet().size());

        return new SnapshotAggregate(
                totalPotential, targetTotal, totalMeasures, levelSnapshot, moduleSnapshot, moduleNames);
    }

    /**
     * 전월 대비(MoM) 증감을 계산한다.
     * 대상 위젯:
     * - Total Measures 증감 (totalMeasures.momDelta)
     * - 레벨 도넛 level별 증감 (levelDonut.items[].momDelta)
     * - 모듈 도넛 module별 증감 (moduleDonut.items[].momDelta)
     */
    private MomDeltaResult loadMomDelta(Long businessId, QueryContext context) {
        List<DashboardMeasureQueryPort.MomHistoryEventRow> events = dashboardMeasureQueryPort.findMomHistoryEvents(
                businessId, context.resolvedYear, context.monthStart, context.nextMonthStart);

        log.debug(
                "===> [DashboardCommon] mom events loaded. businessId={}, year={}, eventCount={}",
                businessId, context.resolvedYear, events.size());

        return calculateMomDelta(businessId, context.resolvedYear, events);
    }

    private MomDeltaResult calculateMomDelta(
            Long businessId,
            int year,
            List<DashboardMeasureQueryPort.MomHistoryEventRow> events) {
        if (events.isEmpty()) {
            return new MomDeltaResult(0L, Map.of(), Map.of());
        }

        List<Long> measureIds = events.stream().map(DashboardMeasureQueryPort.MomHistoryEventRow::getMeasureId)
                .distinct()
                .toList();
        Map<Long, Long> moduleByMeasure = dashboardMeasureQueryPort.findModuleIdsByMeasureIds(measureIds);

        long totalDelta = 0L;
        Map<String, Long> levelDelta = new HashMap<>();
        Map<Long, Long> moduleDelta = new HashMap<>();

        // events are already sorted in adapter query by regDtm asc, historyId asc.
        for (DashboardMeasureQueryPort.MomHistoryEventRow event : events) {
            applyLevelChangeDelta(levelDelta, event);
            applyModuleMoveDelta(moduleDelta, event);

            int sign = deltaSign(event);
            if (sign != 0) {
                totalDelta += sign;
                applySignedLevelDelta(levelDelta, event.getLevelCode(), sign);
                applySignedModuleDelta(moduleDelta, moduleByMeasure, event, sign);
            }
        }

        log.debug(
                "===> [DashboardCommon] mom delta calculated. businessId={}, year={}, totalDelta={}, levelDeltaSize={}, moduleDeltaSize={}",
                businessId, year, totalDelta, levelDelta.size(), moduleDelta.size());

        return new MomDeltaResult(totalDelta, levelDelta, moduleDelta);
    }

    private void applyLevelChangeDelta(
            Map<String, Long> levelDelta,
            DashboardMeasureQueryPort.MomHistoryEventRow event) {
        if (!Boolean.TRUE.equals(event.getChangedLevel())) {
            return;
        }

        String toLevel = event.getLevelCode();
        if (!isLevelCode(toLevel)) {
            return;
        }

        String fromLevel = previousLevelCode(toLevel);
        if (fromLevel == null) {
            return;
        }

        levelDelta.merge(fromLevel, -1L, Long::sum);
        levelDelta.merge(toLevel, 1L, Long::sum);
    }

    private String previousLevelCode(String toLevel) {
        int idx = LEVEL_CODES.indexOf(toLevel);
        if (idx <= 0) {
            return null;
        }
        return LEVEL_CODES.get(idx - 1);
    }

    private void applyModuleMoveDelta(
            Map<Long, Long> moduleDelta,
            DashboardMeasureQueryPort.MomHistoryEventRow event) {
        if (!ComMeasureChangeTypeCode.MOVE_NODE.getCode().equals(event.getChangeTypeCode())
                || !Boolean.TRUE.equals(event.getChangedModule())) {
            return;
        }
        if (event.getFromNodeModuleId() != null) {
            moduleDelta.merge(event.getFromNodeModuleId(), -1L, Long::sum);
        }
        if (event.getToNodeModuleId() != null) {
            moduleDelta.merge(event.getToNodeModuleId(), 1L, Long::sum);
        }
    }

    private void applySignedLevelDelta(Map<String, Long> levelDelta, String levelCode, int sign) {
        if (isLevelCode(levelCode)) {
            levelDelta.merge(levelCode, (long) sign, Long::sum);
        }
    }

    private void applySignedModuleDelta(
            Map<Long, Long> moduleDelta,
            Map<Long, Long> moduleByMeasure,
            DashboardMeasureQueryPort.MomHistoryEventRow event,
            int sign) {
        Long moduleId = event.getToNodeModuleId();
        if (moduleId == null) {
            moduleId = moduleByMeasure.get(event.getMeasureId());
        }
        if (moduleId != null) {
            moduleDelta.merge(moduleId, (long) sign, Long::sum);
        }
    }

    private int deltaSign(DashboardMeasureQueryPort.MomHistoryEventRow event) {
        String changeType = event.getChangeTypeCode();
        if (ComMeasureChangeTypeCode.RESTORE.getCode().equals(changeType)) {
            return 1;
        }
        if (ComMeasureChangeTypeCode.CHANGE_STATUS.getCode().equals(changeType)
                && Boolean.TRUE.equals(event.getChangedStatus())
                && ComMeasureStatusCode.START.getCode().equals(event.getStatusCode())) {
            return 1;
        }
        if (ComMeasureChangeTypeCode.DELETE.getCode().equals(changeType)
                && !ComMeasureStatusCode.Ready.getCode().equals(event.getStatusCode())) {
            return -1;
        }
        if (ComMeasureChangeTypeCode.CHANGE_STATUS.getCode().equals(changeType)
                && Boolean.TRUE.equals(event.getChangedStatus())
                && (ComMeasureStatusCode.COMPLETED.getCode().equals(event.getStatusCode())
                || ComMeasureStatusCode.DROP.getCode().equals(event.getStatusCode()))) {
            return -1;
        }
        return 0;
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
        List<Long> missingNameIds = moduleDelta.keySet().stream()
                .filter(id -> !names.containsKey(id))
                .toList();
        if (!missingNameIds.isEmpty()) {
            names.putAll(dashboardMeasureQueryPort.findModuleNamesByIds(missingNameIds));
        }

        Map<Long, Long> mergedCounts = new HashMap<>(moduleSnapshot);
        for (Long moduleId : moduleDelta.keySet()) {
            mergedCounts.putIfAbsent(moduleId, 0L);
        }

        List<DashboardMeasuresResponse.ModuleItem> items = mergedCounts.entrySet().stream()
                .map(entry -> {
                    DashboardMeasuresResponse.ModuleItem item = new DashboardMeasuresResponse.ModuleItem();
                    item.setModuleId(entry.getKey());
                    item.setModuleName(names.get(entry.getKey()));
                    item.setCount(entry.getValue());
                    item.setMomDelta(moduleDelta.getOrDefault(entry.getKey(), 0L));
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

    private List<BigDecimal> toMonthlyList(DashboardMeasureQueryPort.MonthlyAmountRow row) {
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

    private DashboardMeasuresResponse.MonthlyUpdateSubmission buildMonthlyUpdateSubmission(
            Long businessId, int year, int month, long totalCount) {
        DashboardMeasuresResponse.MonthlyUpdateSubmission dto = new DashboardMeasuresResponse.MonthlyUpdateSubmission();
        long submittedCount = dashboardMeasureQueryPort.countMonthlySubmittedMeasures(businessId, year, month);
        int submissionRate = totalCount == 0 ? 0 : (int) Math.round((submittedCount * 100.0) / totalCount);

        dto.setTotalCount(totalCount);
        dto.setSubmittedCount(submittedCount);
        dto.setSubmissionRate(submissionRate);
        return dto;
    }

    private Map<String, Long> toLevelMap(List<DashboardMeasureQueryPort.LevelCountRow> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (DashboardMeasureQueryPort.LevelCountRow row : rows) {
            result.put(row.getLevelCode(), row.getCount());
        }
        return result;
    }

    private boolean isLevelCode(String levelCode) {
        return LEVEL_CODES.contains(levelCode);
    }

    private static class QueryContext {
        private final ZonedDateTime now;
        private final int resolvedYear;
        private final LocalDateTime monthStart;
        private final LocalDateTime nextMonthStart;

        private QueryContext(ZonedDateTime now, int resolvedYear, LocalDateTime monthStart, LocalDateTime nextMonthStart) {
            this.now = now;
            this.resolvedYear = resolvedYear;
            this.monthStart = monthStart;
            this.nextMonthStart = nextMonthStart;
        }
    }

    private static class SnapshotAggregate {
        private final BigDecimal totalPotential;
        private final BigDecimal targetTotal;
        private final long totalMeasures;
        private final Map<String, Long> levelSnapshot;
        private final Map<Long, Long> moduleSnapshot;
        private final Map<Long, String> moduleNames;

        private SnapshotAggregate(
                BigDecimal totalPotential,
                BigDecimal targetTotal,
                long totalMeasures,
                Map<String, Long> levelSnapshot,
                Map<Long, Long> moduleSnapshot,
                Map<Long, String> moduleNames) {
            this.totalPotential = totalPotential;
            this.targetTotal = targetTotal;
            this.totalMeasures = totalMeasures;
            this.levelSnapshot = levelSnapshot;
            this.moduleSnapshot = moduleSnapshot;
            this.moduleNames = moduleNames;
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
