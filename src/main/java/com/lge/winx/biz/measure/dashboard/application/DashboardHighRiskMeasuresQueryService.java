package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskIdleResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskOverdueResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskShortfallResponse;
import com.lge.winx.biz.measure.dashboard.application.model.ShortfallResult;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardHighRiskMeasuresQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardHighRiskMeasuresQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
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
public class DashboardHighRiskMeasuresQueryService implements DashboardHighRiskMeasuresQueryUseCase {

    private static final int DEFAULT_SIZE = 7;

    private final DashboardHighRiskMeasuresQueryPort dashboardHighRiskMeasuresQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;
    private final DashboardShortfallCalculator dashboardShortfallCalculator;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public HighRiskIdleResponse getIdleMeasures(Long businessId, Integer year, Integer size, String lang) {
        QueryContext ctx = resolveQueryContext(year, size);

        List<DashboardHighRiskMeasuresQueryPort.IdleRow> rows =
                dashboardHighRiskMeasuresQueryPort.findIdleTopMeasures(businessId, ctx.year(), ctx.size());
        Map<Long, OwnerInfo> ownerInfoMap = fetchOwnerInfoMap(
                rows.stream()
                        .map(DashboardHighRiskMeasuresQueryPort.IdleRow::getOwnerId)
                        .toList(),
                lang);

        HighRiskIdleResponse response = new HighRiskIdleResponse();
        response.setAsOf(ctx.now().toOffsetDateTime());
        response.setScope(scope(businessId, ctx.year(), ctx.size()));
        response.setItems(rows.stream().map(row -> toIdleItem(row, ownerInfoMap)).toList());
        return response;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public HighRiskShortfallResponse getShortfallMeasures(Long businessId, Integer year, CurrencyCode currency, Integer size, String lang) {
        QueryContext ctx = resolveQueryContext(year, size);
        CurrencyCode requestedCurrency = currency == null ? CurrencyCode.KRW : currency;

        // 1) 월별 raw 데이터 조회
        List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> planRows =
                dashboardHighRiskMeasuresQueryPort.findShortfallPlanMonthlyByMeasure(businessId, ctx.year());
        List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> potentialRows =
                dashboardHighRiskMeasuresQueryPort.findShortfallPotentialMonthlyByMeasure(businessId, ctx.year());

        // 2) 환율 컨텍스트 생성 후 shortfall 계산 위임
        DashboardCurrencyConverter.RequestContext fx =
                dashboardCurrencyConverter.newContext(businessId, ctx.year(), requestedCurrency);
        List<ShortfallResult> results =
                dashboardShortfallCalculator.calculateTopShortfalls(planRows, potentialRows, fx, ctx.size());
        Map<Long, OwnerInfo> ownerInfoMap = fetchOwnerInfoMap(
                results.stream()
                        .map(ShortfallResult::ownerId)
                        .toList(),
                lang);

        // 3) 응답 조립
        HighRiskShortfallResponse response = new HighRiskShortfallResponse();
        response.setAsOf(ctx.now().toOffsetDateTime());
        HighRiskShortfallResponse.Scope scope = new HighRiskShortfallResponse.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(ctx.year());
        scope.setCurrency(requestedCurrency.getCode());
        scope.setSize(ctx.size());
        response.setScope(scope);
        response.setItems(results.stream().map(result -> toShortfallItem(result, ownerInfoMap)).toList());
        return response;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public HighRiskOverdueResponse getOverdueMeasures(Long businessId, Integer year, Integer size, String lang) {
        QueryContext ctx = resolveQueryContext(year, size);

        List<DashboardHighRiskMeasuresQueryPort.OverdueRow> rows =
                dashboardHighRiskMeasuresQueryPort.findOverdueTopMeasures(businessId, ctx.year(), ctx.size());
        Map<Long, OwnerInfo> ownerInfoMap = fetchOwnerInfoMap(
                rows.stream()
                        .map(DashboardHighRiskMeasuresQueryPort.OverdueRow::getOwnerId)
                        .toList(),
                lang);

        HighRiskOverdueResponse response = new HighRiskOverdueResponse();
        response.setAsOf(ctx.now().toOffsetDateTime());
        response.setScope(scopeOverdue(businessId, ctx.year(), ctx.size()));
        response.setItems(rows.stream().map(row -> toOverdueItem(row, ownerInfoMap)).toList());
        return response;
    }

    private HighRiskIdleResponse.Scope scope(Long businessId, int year, int size) {
        HighRiskIdleResponse.Scope scope = new HighRiskIdleResponse.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(year);
        scope.setSize(size);
        return scope;
    }

    private HighRiskOverdueResponse.Scope scopeOverdue(Long businessId, int year, int size) {
        HighRiskOverdueResponse.Scope scope = new HighRiskOverdueResponse.Scope();
        scope.setBusinessId(businessId);
        scope.setYear(year);
        scope.setSize(size);
        return scope;
    }

    private HighRiskIdleResponse.Item toIdleItem(
            DashboardHighRiskMeasuresQueryPort.IdleRow row,
            Map<Long, OwnerInfo> ownerInfoMap) {
        HighRiskIdleResponse.Item item = new HighRiskIdleResponse.Item();
        item.setNodeMeasureId(row.getNodeMeasureId());
        item.setTrackingId(row.getTrackingId());
        item.setModuleName(row.getModuleName());
        item.setMeasureName(row.getMeasureName());
        item.setMeasureLevelCode(row.getMeasureLevelCode());
        item.setOwnerId(row.getOwnerId());
        OwnerInfo ownerInfo = row.getOwnerId() != null ? ownerInfoMap.get(row.getOwnerId()) : null;
        item.setOwnerName(ownerInfo != null ? ownerInfo.name() : null);
        item.setOwnerPositionName(ownerInfo != null ? ownerInfo.positionName() : null);
        item.setLastUpdate(toOffsetDateTime(row.getLastUpdate()));
        item.setIsSecure(row.getIsSecure());
        return item;
    }

    private HighRiskShortfallResponse.Item toShortfallItem(
            ShortfallResult result,
            Map<Long, OwnerInfo> ownerInfoMap) {
        HighRiskShortfallResponse.Item item = new HighRiskShortfallResponse.Item();
        item.setNodeMeasureId(result.nodeMeasureId());
        item.setTrackingId(result.trackingId());
        item.setModuleName(result.moduleName());
        item.setMeasureName(result.measureName());
        item.setOwnerId(result.ownerId());
        OwnerInfo ownerInfo = result.ownerId() != null ? ownerInfoMap.get(result.ownerId()) : null;
        item.setOwnerName(ownerInfo != null ? ownerInfo.name() : null);
        item.setOwnerPositionName(ownerInfo != null ? ownerInfo.positionName() : null);
        item.setAnnualPlan(result.annualPlan());
        item.setAnnualPotential(result.annualPotential());
        item.setAnnualDiff(result.annualDiff());
        item.setIsSecure(result.isSecure());
        return item;
    }

    private HighRiskOverdueResponse.Item toOverdueItem(
            DashboardHighRiskMeasuresQueryPort.OverdueRow row,
            Map<Long, OwnerInfo> ownerInfoMap) {
        HighRiskOverdueResponse.Item item = new HighRiskOverdueResponse.Item();
        item.setNodeMeasureId(row.getNodeMeasureId());
        item.setTrackingId(row.getTrackingId());
        item.setModuleName(row.getModuleName());
        item.setMeasureName(row.getMeasureName());
        item.setOwnerId(row.getOwnerId());
        OwnerInfo ownerInfo = row.getOwnerId() != null ? ownerInfoMap.get(row.getOwnerId()) : null;
        item.setOwnerName(ownerInfo != null ? ownerInfo.name() : null);
        item.setOwnerPositionName(ownerInfo != null ? ownerInfo.positionName() : null);
        item.setPlanEndDate(row.getPlanEndDate());
        item.setEndDate(row.getEndDate());
        item.setDiffEndDay(row.getDiffEndDay());
        item.setIsSecure(row.getIsSecure());
        return item;
    }

    private Map<Long, OwnerInfo> fetchOwnerInfoMap(List<Long> ownerIds, String lang) {
        Map<String, String> positionNameByCode = comCodeQueryUseCase.getPositions(lang).stream()
                .collect(Collectors.toMap(
                        com.lge.winx.common.api.dto.ComCodeResponse::getCode,
                        com.lge.winx.common.api.dto.ComCodeResponse::getName,
                        (a, b) -> a));

        return userExistenceUseCase.findAllById(ownerIds.stream()
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList()).stream()
                .collect(Collectors.toMap(
                        User::getId,
                        user -> new OwnerInfo(
                                user.getName(),
                                user.getPositionCode() == null ? null : positionNameByCode.get(user.getPositionCode())),
                        (a, b) -> a));
    }

    /**
     * 공통 요청 파라미터(year, size) 해석.
     * - year: currentYear만 허용
     * - size: 기본 7, 허용 1~50
     */
    private QueryContext resolveQueryContext(Integer year, Integer size) {
        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int resolvedYear = resolveAndValidateYear(year, now.getYear());
        int resolvedSize = validateAndResolveSize(size);
        return new QueryContext(now, resolvedYear, resolvedSize);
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

    private int validateAndResolveSize(Integer size) {
        if (size == null) {
            return DEFAULT_SIZE;
        }
        if (size < 1 || size > 50) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "size must be between 1 and 50.");
        }
        return size;
    }

    private OffsetDateTime toOffsetDateTime(java.time.LocalDateTime value) {
        return value == null ? null : value.atZone(AppClock.getDefaultZoneId()).toOffsetDateTime();
    }

    private record OwnerInfo(String name, String positionName) { }

    private record QueryContext(ZonedDateTime now, int year, int size) { }
}
