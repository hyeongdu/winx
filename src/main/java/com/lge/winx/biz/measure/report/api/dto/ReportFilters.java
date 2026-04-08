package com.lge.winx.biz.measure.report.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Report 조회 필터")
public class ReportFilters {

    @Schema(description = "Module ID 목록")
    private List<Long> moduleIds;

    @Schema(description = "Legal Entity 코드 목록")
    private List<String> legalEntityCodes;

    @Schema(description = "상태 코드 목록")
    private List<String> statusCodes;

    @Schema(description = "통화 코드 (예: KRW, USD)")
    private String currencyCode;

    @Schema(description = "Measure 조회 연도 (예: 2025) - startYear <= 해당연도 <= endYear 인 measure 조회")
    private Integer measureYear;

    @Schema(description = "Potential 조회 연도 목록 (예: [2024, 2025])")
    private List<Integer> potentialYears;

    @Schema(description = "Potential 시나리오 (PLAN, ACT_FC)")
    private String potentialScenario;

    @Schema(description = "Potential 뷰 (JAN, FEB, ..., TOTAL)")
    private String potentialView;

}
