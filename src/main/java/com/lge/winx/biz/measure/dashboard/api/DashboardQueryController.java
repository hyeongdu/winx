package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewV2Response;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewMeasureListResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardMeasuresQueryUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardModuleTrendsQueryUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardProgressViewQueryUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardProgressViewV2QueryUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardTargetViewQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Dashboard", description = "사업부 대시보드 조회 API")
@RestController
@RequestMapping("/v2/dashboard")
@RequiredArgsConstructor
@Validated
public class DashboardQueryController {

    private final DashboardMeasuresQueryUseCase dashboardMeasuresQueryUseCase;
    private final DashboardModuleTrendsQueryUseCase dashboardModuleTrendsQueryUseCase;
    private final DashboardProgressViewQueryUseCase dashboardProgressViewQueryUseCase;
    private final DashboardTargetViewQueryUseCase dashboardTargetViewQueryUseCase;
    private final DashboardProgressViewV2QueryUseCase dashboardProgressViewV2QueryUseCase;

    @GetMapping("/business-home/common")
    @Operation(
            summary = "공통 대시보드 집계 조회",
            description = "공통 대시보드의 핵심 위젯을 단일 응답으로 조회합니다. "
                    + "현재 버전은 현재 연도(currentYear, Asia/Seoul)만 지원합니다. "
                    + "year 미입력 시 서버 현재 연도를 사용하며, year 입력 시 currentYear와 다르면 400(INVALID_REQUEST)를 반환합니다. "
                    + "스냅샷 집계는 status(Drop/Ready) 제외 + is_active=true 조건을 적용합니다. "
                    + "temp 노드(is_tmp=true) 하위 measure는 집계에서 제외합니다. "
                    + "MoM(전월 대비) 모수는 status/is_active 필터 없이 business/year 범위만 적용합니다. "
                    + "실질 유입(+1)은 CHANGE_STATUS(05) + is_changed_measure_status_code=true + measure_status_code=START(00) 조건입니다.")
    public DashboardMeasuresResponse getCommonMeasures(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재 연도 사용. 현재 버전은 currentYear만 허용하며 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 통화 코드", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency) {
        return dashboardMeasuresQueryUseCase.getCommonMeasures(businessId, year, currency);
    }

    @GetMapping("/business-home/module-trends")
    @Operation(
            summary = "모듈별 월간 Potential 트렌드 조회",
            description = "모듈별 막대 그래프 위젯 데이터(module별 월간 Potential + module target)를 조회합니다. "
                    + "현재 버전은 현재 연도(currentYear, Asia/Seoul)만 지원합니다. "
                    + "year 미입력 시 서버 현재 연도를 사용하며, year 입력 시 currentYear와 다르면 400(INVALID_REQUEST)를 반환합니다. "
                    + "months는 현재월 기준으로 역산하되 요청 year 내부 월만 반환합니다. "
                    + "예: 현재월이 2월이고 months=6이면 1~2월만 반환합니다. "
                    + "temp 노드(is_tmp=true) 하위 measure는 집계에서 제외합니다.")
    public ModuleTrendsResponse getModuleTrends(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재 연도 사용. 현재 버전은 currentYear만 허용하며 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 개월 수(옵션). 기본값 3, 허용 범위 1~12", example = "3")
            @Min(1)
            @Max(12)
            @RequestParam(required = false, defaultValue = "3") Integer months,
            @Parameter(description = "조회 통화 코드", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency) {
        return dashboardModuleTrendsQueryUseCase.getModuleTrends(businessId, year, months, currency);
    }

    @GetMapping("/progress-view")
    @Operation(
            summary = "Progress View 대시보드 조회",
            description = "Progress View의 도넛/월별 스택 차트 데이터를 조회합니다. "
                    + "year는 옵션이며 currentYear(Asia/Seoul)만 허용합니다. "
                    + "year가 currentYear와 다르면 400(INVALID_REQUEST)을 반환합니다. "
                    + "필터는 initiative > project > workstream > module 우선순위로 실제 집계 대상(effectiveFilter)에 적용됩니다. "
                    + "모든 필터가 null인 경우 사업부 전체 기준으로 집계합니다. "
                    + "temp 노드(is_tmp=true) 하위 measure는 집계에서 제외합니다. "
                    + "입력 filterInputs는 응답 scope에 그대로 포함되며, 집계는 effectiveFilter 기준으로 수행됩니다. "
                    + "ratio(countRatio, amountRatio)는 business total 기준의 0~1 값으로 제공합니다. "
                    + "월별 스택 데이터는 항상 1~12월 전체를 제공하며 currentMonth를 함께 제공합니다.")
    public ProgressViewResponse getProgressView(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재 연도 사용. 현재 버전은 currentYear만 허용하며 다르면 400(INVALID_REQUEST)")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 통화 코드", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency,
            @Parameter(description = "모듈 ID(옵션)")
            @RequestParam(required = false) Long moduleId,
            @Parameter(description = "워크스트림 ID(옵션)")
            @RequestParam(required = false) Long workstreamId,
            @Parameter(description = "프로젝트 ID(옵션)")
            @RequestParam(required = false) Long projectId,
            @Parameter(description = "이니셔티브 ID(옵션)")
            @RequestParam(required = false) Long initiativeId) {
        return dashboardProgressViewQueryUseCase.getProgressView(
                businessId, year, currency, moduleId, workstreamId, projectId, initiativeId);
    }

    @GetMapping("/target-view")
    @Operation(
            summary = "Target View 대시보드 조회",
            description = "Target View의 Potential Trend, Potential by Module, Potential Trend Table 데이터를 조회합니다. "
                    + "year는 옵션이며 currentYear(Asia/Seoul)만 지원합니다. "
                    + "year가 currentYear와 다르면 400(INVALID_REQUEST)을 반환합니다. "
                    + "periodType은 MONTH 또는 QUARTER이며, quarter는 3개월 단위(Q1~Q4) 합계로 계산합니다. "
                    + "통화 변환은 기존 대시보드와 동일한 환율 계산 규칙을 사용합니다. "
                    + "모듈 목록은 활성 모듈 전체를 반환하고, 데이터가 없는 모듈은 0으로 채워 응답합니다. "
                    + "diff는 potential - target(부호 포함)으로 계산됩니다.")
    public TargetViewResponse getTargetView(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재 연도 사용. 현재 버전은 currentYear만 허용하며 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 통화 코드", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency,
            @Parameter(description = "집계 주기(MONTH|QUARTER, 대소문자 허용)", example = "MONTH")
            @NotNull
            @RequestParam String periodType) {
        return dashboardTargetViewQueryUseCase.getTargetView(businessId, year, currency, periodType);
    }

    @GetMapping("/target-view/measures")
    @Operation(
            summary = "Target View Act/FC 셀 Measure 목록 조회",
            description = "Target View의 Potential Trend Table에서 Act/FC 셀 클릭 시 Measure 목록을 조회합니다. "
                    + "year는 옵션이며 currentYear(Asia/Seoul)만 허용합니다. "
                    + "periodType은 MONTH|QUARTER, periodNo는 MONTH일 때 1~12 / QUARTER일 때 1~4 입니다. "
                    + "moduleId 미입력 시 Total 기준 목록을 조회합니다. "
                    + "응답은 periodPotential > 0 인 Measure만 포함하며 Slice 방식(cursor,size)으로 조회합니다.")
    public TargetViewMeasureListResponse getTargetViewMeasures(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재연도 사용. 현재 버전은 currentYear만 허용하며, 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "집계 주기(MONTH|QUARTER, 대소문자 허용)", example = "MONTH")
            @NotNull
            @RequestParam String periodType,
            @Parameter(description = "조회 주기 번호(MONTH:1~12, QUARTER:1~4, 미입력 시 연간 기준)")
            @RequestParam(required = false) Integer periodNo,
            @Parameter(description = "모듈 ID(옵션, 미입력 시 Total 기준)")
            @RequestParam(required = false) Long moduleId,
            @Parameter(description = "다음 조회용 커서(직전 응답의 nextCursor)", example = "M068607")
            @RequestParam(required = false) String cursor,
            @Parameter(description = "슬라이스 크기", example = "20")
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        return dashboardTargetViewQueryUseCase.getTargetViewMeasures(
                businessId, year, periodType, periodNo, moduleId, cursor, size);
    }


    @GetMapping("/progress-view/new")
    @Operation(summary = "Progress View V2 대시보드 조회 (필터 연동 dimension 동적 전환)")
    public ProgressViewV2Response getProgressViewV2(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션)")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 통화 코드", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency,
            @Parameter(description = "모듈 ID(옵션)")
            @RequestParam(required = false) Long moduleId,
            @Parameter(description = "워크스트림 ID(옵션)")
            @RequestParam(required = false) Long workstreamId,
            @Parameter(description = "프로젝트 ID(옵션)")
            @RequestParam(required = false) Long projectId,
            @Parameter(description = "이니셔티브 ID(옵션)")
            @RequestParam(required = false) Long initiativeId) {
        return dashboardProgressViewV2QueryUseCase.getProgressView(
                businessId, year, currency, moduleId, workstreamId, projectId, initiativeId);
    }
}
