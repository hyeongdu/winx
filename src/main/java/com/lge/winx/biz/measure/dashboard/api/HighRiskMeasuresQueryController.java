package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskIdleResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskOverdueResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskShortfallResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardHighRiskMeasuresQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Dashboard High Risk Measures", description = "홈 대시보드 High Risk Measures 조회 API")
@RestController
@RequestMapping("/v2/dashboard/business-home/high-risk-measures")
@RequiredArgsConstructor
@Validated
public class HighRiskMeasuresQueryController {

    private final DashboardHighRiskMeasuresQueryUseCase dashboardHighRiskMeasuresQueryUseCase;

    @GetMapping("/idle")
    @Operation(
            summary = "High Risk - Idle 조회",
            description = "장기 미업데이트 과제를 조회합니다. "
                    + "공통 스코프는 businessId/currentYear/START(00)/is_active=true 이며, temp initiative 하위 measure는 제외됩니다. "
                    + "measure_log_target_code IN (00,01,02) 로그를 기준으로 과제별 마지막 수정시각(MAX)을 구하고, 오래된 순으로 상위 건을 조회합니다. "
                    + "각 항목에 isSecure 포함.")
    public HighRiskIdleResponse getIdleMeasures(
            @Parameter(description = "Business ID", example = "1") @NotNull @RequestParam Long businessId,
            @Parameter(description = "Year (optional, current year only)", example = "2026") @RequestParam(required = false) Integer year,
            @Parameter(description = "Top size (default 7, max 50)", example = "7") @RequestParam(required = false) Integer size,
            @Parameter(description = "Language (ko|en)", example = "ko") @RequestParam(required = false, defaultValue = "ko") String lang) {
        return dashboardHighRiskMeasuresQueryUseCase.getIdleMeasures(businessId, year, size, lang);
    }

    @GetMapping("/shortfall")
    @Operation(
            summary = "High Risk - Shortfall 조회",
            description = "Plan 대비 Act/FC 부족 과제를 조회합니다. "
                    + "measure_level_code >= '02'인 과제만 대상이며, "
                    + "월별 plan/potential 합산 후 사용자 선택 통화 기준 환율을 월별 적용하여 연간 합계를 계산합니다. "
                    + "annualDiff(potential - plan) < 0 인 과제만 대상이며, annualDiff 내림차순으로 상위 건을 조회합니다. 각 항목에 isSecure 포함.")
    public HighRiskShortfallResponse getShortfallMeasures(
            @Parameter(description = "Business ID", example = "1") @NotNull @RequestParam Long businessId,
            @Parameter(description = "Year (optional, current year only)", example = "2026") @RequestParam(required = false) Integer year,
            @Parameter(description = "Currency code", example = "KRW") @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency,
            @Parameter(description = "Top size (default 7, max 50)", example = "7") @RequestParam(required = false) Integer size,
            @Parameter(description = "Language (ko|en)", example = "ko") @RequestParam(required = false, defaultValue = "ko") String lang) {
        return dashboardHighRiskMeasuresQueryUseCase.getShortfallMeasures(businessId, year, currency, size, lang);
    }

    @GetMapping("/overdue")
    @Operation(
            summary = "High Risk - Overdue 조회",
            description = "Task 일정 지연 과제를 조회합니다. "
                    + "과제별 Started(01) task 중 최신 task 1건을 기준으로 diff_end_day를 평가합니다. "
                    + "diff_end_day > 0 인 과제만 대상이며, diff_end_day 내림차순으로 상위 건을 조회합니다. 각 항목에 isSecure 포함.")
    public HighRiskOverdueResponse getOverdueMeasures(
            @Parameter(description = "Business ID", example = "1") @NotNull @RequestParam Long businessId,
            @Parameter(description = "Year (optional, current year only)", example = "2026") @RequestParam(required = false) Integer year,
            @Parameter(description = "Top size (default 7, max 50)", example = "7") @RequestParam(required = false) Integer size,
            @Parameter(description = "Language (ko|en)", example = "ko") @RequestParam(required = false, defaultValue = "ko") String lang) {
        return dashboardHighRiskMeasuresQueryUseCase.getOverdueMeasures(businessId, year, size, lang);
    }
}
