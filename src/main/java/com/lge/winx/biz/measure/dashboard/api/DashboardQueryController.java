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
                    + "응답 필드 기준으로 Total Potential Act/FC(totalPotentialActFc), "
                    + "Total Measures(totalMeasures), 레벨 도넛(levelDonut), "
                    + "모듈 도넛(moduleDonut), My Measures(myMeasures)를 제공합니다. "
                    + "year 미입력 시 서버 현재연도(Asia/Seoul)를 사용합니다. "
                    + "현재 스냅샷 집계는 status(Completed/Drop) 제외 + is_active=true 조건을 적용하고, "
                    + "MoM(전월 대비) 집계 모수는 status/is_active 필터 없이 business/year 범위만 적용합니다. "
                    + "초기 대시보드 렌더링 성능을 위해 상대적으로 가벼운 집계 위젯을 본 API로 묶었습니다.")
    public DashboardMeasuresResponse getCommonMeasures(
            @Parameter(description = "사업 ID", example = "10")
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재연도 사용", example = "2026")
            @RequestParam(required = false) Integer year) {
        return dashboardMeasuresQueryUseCase.getCommonMeasures(businessId, year);
    }

    @GetMapping("/module-trends")
    @Operation(
            summary = "모듈별 월간 Potential 트렌드 조회",
            description = "모듈별 막대그래프 위젯 데이터(module별 월간 Potential + module target)를 조회합니다. "
                    + "year 미입력 시 서버 현재연도(Asia/Seoul), months 미입력 시 3을 사용합니다. "
                    + "months는 현재월 기준으로 역산하되 요청 year 내부 월만 반환합니다. "
                    + "예: 현재월이 2월이고 months=6이면 1~2월만 반환합니다. "
                    + "모듈 수 x 월 수에 따라 데이터량이 커질 수 있어, "
                    + "초기 화면 진입 시 응답 지연을 줄이기 위해 메인 집계 API와 분리했습니다.")
    public ModuleTrendsResponse getModuleTrends(
            @Parameter(description = "사업 ID", example = "10")
            @RequestParam Long businessId,
            @Parameter(description = "조회 연도(옵션). 미입력 시 서버 현재연도 사용", example = "2026")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "조회 개월 수(옵션). 기본값 3, 허용 범위 1~12", example = "3")
            @Min(1)
            @Max(12)
            @RequestParam(required = false, defaultValue = "3") Integer months) {
        return dashboardModuleTrendsQueryUseCase.getModuleTrends(businessId, year, months);
    }
}
