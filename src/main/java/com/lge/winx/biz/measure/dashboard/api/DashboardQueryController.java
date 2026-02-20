package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardMeasuresQueryUseCase;
import com.lge.winx.biz.measure.dashboard.application.port.DashboardModuleTrendsQueryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Business Home Dashboard", description = "사업부 선택 후 메인 화면(홈) 대시보드 위젯 조회 API")
@RestController
@RequestMapping("/v2/dashboard/business-home")
@RequiredArgsConstructor
@Validated
public class DashboardQueryController {

    private final DashboardMeasuresQueryUseCase dashboardMeasuresQueryUseCase;
    private final DashboardModuleTrendsQueryUseCase dashboardModuleTrendsQueryUseCase;

    @GetMapping("/common")
    @Operation(
            summary = "공통 대시보드 집계 조회",
            description = "공통 대시보드의 핵심 위젯을 단일 응답으로 조회합니다. "
                    + "현재 버전은 현재 연도(currentYear, Asia/Seoul)만 지원합니다. "
                    + "year 미입력 시 서버 현재연도를 사용하고, year를 입력한 경우 currentYear와 동일할 때만 허용합니다. "
                    + "year가 currentYear와 다르면 400(INVALID_REQUEST)를 반환합니다. "
                    + "현재 스냅샷 집계는 status(Completed/Drop/Ready) 제외 + is_active=true 조건을 적용하고, "
                    + "MoM(전월 대비) 집계 모수는 status/is_active 필터 없이 business/year 범위만 적용합니다. "
                    + "실질 유입(+1) 조건은 CHANGE_STATUS(05) + is_changed_measure_status_code=true + measure_status_code=START(00) 입니다.")
    public DashboardMeasuresResponse getCommonMeasures(
            @Parameter(description = "사업 ID", example = "10")
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재연도 사용. 현재 버전은 currentYear만 허용하며, 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year) {
        return dashboardMeasuresQueryUseCase.getCommonMeasures(businessId, year);
    }

    @GetMapping("/module-trends")
    @Operation(
            summary = "모듈별 월간 Potential 트렌드 조회",
            description = "모듈별 막대그래프 위젯 데이터(module별 월간 Potential + module target)를 조회합니다. "
                    + "현재 버전은 현재 연도(currentYear, Asia/Seoul)만 지원합니다. "
                    + "year 미입력 시 서버 현재연도를 사용하고, year를 입력한 경우 currentYear와 동일할 때만 허용합니다. "
                    + "year가 currentYear와 다르면 400(INVALID_REQUEST)를 반환합니다. "
                    + "months는 현재월 기준으로 역산하되 요청 year 내부 월만 반환합니다. "
                    + "예: 현재월이 2월이고 months=6이면 1~2월만 반환합니다.")
    public ModuleTrendsResponse getModuleTrends(
            @Parameter(description = "사업 ID", example = "10")
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재연도 사용. 현재 버전은 currentYear만 허용하며, 다르면 400(INVALID_REQUEST)", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 개월 수(옵션). 기본값 3, 허용 범위 1~12", example = "3")
            @Min(1)
            @Max(12)
            @RequestParam(required = false, defaultValue = "3") Integer months) {
        return dashboardModuleTrendsQueryUseCase.getModuleTrends(businessId, year, months);
    }
}
