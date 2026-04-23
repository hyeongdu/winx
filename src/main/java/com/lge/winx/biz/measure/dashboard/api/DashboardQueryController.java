package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewV2Response;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewMeasureListResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardMeasuresQueryUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardModuleTrendsQueryUseCase;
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
    private final DashboardTargetViewQueryUseCase dashboardTargetViewQueryUseCase;
    private final DashboardProgressViewV2QueryUseCase dashboardProgressViewV2QueryUseCase;

    @GetMapping("/business-home/common")
    @Operation(
            summary = "공통 대시보드 지표 조회",
            description = "공통 대시보드의 요약 지표를 단일 응답으로 조회합니다. "
                    + "현재 버전은 현재 연도(currentYear, Asia/Seoul)만 지원합니다. year 미입력 시 서버 현재 연도를 사용하고, year 입력 값이 currentYear와 다르면 400(INVALID_REQUEST)을 반환합니다. "
                    + "현재 집계(live)는 business 하위 measure 중 is_active=true, initiative.is_tmp=false, status(Drop/Ready 제외), startYear~endYear에 현재 연도가 포함되는 measure를 대상으로 계산합니다. "
                    + "Total Measures, Level Donut, Module Donut의 현재값은 모두 이 live 기준 모집단을 사용합니다. "
                    + "MoM(전월 대비)은 node_measure_history 이벤트가 아니라 measure_annual_forecast snapshot과 현재 live 값을 직접 비교해서 계산합니다. "
                    + "비교 기준 월은 Module Trends와 동일한 live month 규칙을 사용합니다. 이전달 snapshot이 있으면 현재달 live를 사용하고, 이전달 snapshot이 없으면 이전달 live를 사용합니다. "
                    + "그 다음 비교 월은 liveMonth-1로 계산하며, 해당 월 snapshot이 실제로 존재할 때만 MoM을 계산합니다. 비교 월 snapshot이 없으면 total/level/module의 momDelta는 모두 0으로 반환합니다. "
                    + "이전 snapshot 비교는 measure_annual_forecast에 저장된 당시 measure_status_code 기준으로 Drop/Ready를 제외한 measure를 대상으로 하며, 통화별 row 중복은 measure 기준으로 제거한 뒤 count를 계산합니다. "
                    + "Module Donut의 momDelta는 현재 활성 모듈 기준으로 노출하되, 이전 snapshot에만 있고 현재는 없는 모듈 감소분은 Deleted Module 버킷으로 합산하며 값이 0이 아닐 때만 응답에 포함합니다.")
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
            description = "모듈별 최근 3개 막대(이전 2개 snapshot + 마지막 1개 live)의 annual total 트렌드와 module target을 조회합니다. "
                    + "year는 현재 연도(Asia/Seoul)만 지원하며, 미입력 시 서버 현재 연도를 사용합니다. "
                    + "현재 버전은 3개 막대 고정으로 응답하며, live month는 Progress View V2와 동일하게 이전달 snapshot 존재 여부를 기준으로 결정합니다. "
                    + "노출 월은 live month 기준 직전 2개월과 live month 총 3개월입니다. 첫 번째와 두 번째 막대는 snapshot, 세 번째 막대는 live 데이터를 사용합니다. "
                    + "live 데이터는 measure_potential / measure_potential_detail 기준이며, 집계 대상 measure는 business 하위에서 is_active=true, initiative.is_tmp=false, status(Drop/Ready 제외), startYear~endYear에 현재 연도가 포함되는 measure입니다. "
                    + "live 데이터는 요청 통화 기준으로 월별 환율을 적용한 뒤, 각 막대의 월까지 합계를 ACT, 해당 막대의 다음달 이후 합계를 FC로 나눠 반환합니다. "
                    + "snapshot 데이터는 measure_annual_forecast에 저장된 당시의 node 경로, measure_status_code, measure_level_code 기준으로 필터링하고, 요청 통화(currency_code)와 일치하는 데이터만 조회합니다. "
                    + "snapshot도 total_amount_jan~dec의 연간 합계를 사용하며, 각 막대의 월까지 합계를 ACT, 해당 막대의 다음달 이후 합계를 FC로 나눠 반환하고 추가 환율 계산은 하지 않습니다.")
    public ModuleTrendsResponse getModuleTrends(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재 연도 사용. 현재 버전은 currentYear만 허용하고 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 개월 수(현재 버전은 3개 막대 고정 응답)", example = "3")
            @Min(1)
            @Max(12)
            @RequestParam(required = false, defaultValue = "3") Integer months,
            @Parameter(description = "조회 통화 코드", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency) {
        return dashboardModuleTrendsQueryUseCase.getModuleTrends(businessId, year, months, currency);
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
            @Parameter(description = "Currency code", example = "KRW")
            @RequestParam(required = false, defaultValue = "KRW") CurrencyCode currency,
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
                businessId, year, currency, periodType, periodNo, moduleId, cursor, size);
    }


    @GetMapping("/progress-view")
    @Operation(
            summary = "Progress View V2 대시보드 조회 (필터 연동 dimension 동적 전환)",
            description = "Progress View V2의 totals, donut, stacked 데이터를 조회합니다. "
                    + "year는 현재 연도(Asia/Seoul)만 지원하며, 미입력 시 서버 현재 연도를 사용합니다. "
                    + "필터를 선택하지 않으면 module 기준, module 선택 시 workstream 기준, workstream 선택 시 project/직속 initiative 기준, project 선택 시 initiative 기준, initiative 선택 시 measure 기준으로 dimension이 동적으로 전환됩니다. "
                    + "totals와 donut은 현행화 live 데이터(measure_potential / measure_potential_detail)를 기준으로 집계하며, 요청 통화 기준으로 월별 환율을 적용해 합산합니다. "
                    + "live 데이터(totals, donut, live annual total)의 집계 대상 measure는 business 하위에서 is_active=true, initiative.is_tmp=false, status(Drop/Ready 제외), startYear~endYear에 현재 연도가 포함되는 measure입니다. "
                    + "stacked는 월별 potential 금액이 아니라 각 월 시점의 annual total을 내려주며, snapshot이 있는 월은 measure_annual_forecast의 캡처 데이터를 사용하고, snapshot이 없는 월은 정책상 선택된 live month 1개만 현행화 데이터로 채우고 나머지 월은 0으로 반환합니다. "
                    + "snapshot 조회 시에는 measure_annual_forecast에 캡처된 당시의 node 경로(node_business/module/workstream/project/initiative/measure), measure_status_code, measure_level_code를 기준으로 필터링합니다. "
                    + "status는 캡처 당시 기준으로 Drop/Ready를 제외하고, level stacked의 snapshot 데이터는 measure_level_code가 IL2 이상인 데이터만 조회합니다. "
                    + "또한 snapshot은 요청 통화(currency_code)와 일치하는 데이터만 조회하며, measure_annual_forecast에 저장된 금액을 그대로 사용하므로 추가 환율 계산은 하지 않습니다.")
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
