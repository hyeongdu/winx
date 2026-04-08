package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 영역 응답 (Plan 및 Act/FC)")
public class PotentialExecutionSectionResponse {

    @Schema(description = "Currency 코드 (KRW, USD, EUR). 미입력 시 기존값 유지")
    private String currency;

    @Schema(description = "Potential Plan (계획) 목록")
    private List<PotentialExecutionItemResponse> planList;

    @Schema(description = "Potential Act/FC (실제/예상) 목록")
    private List<PotentialExecutionItemResponse> executionList;

    @Schema(description = "Operating Income 월별 목록 - Plan (AC0051 영업외이익, AC0052 기타KPIs 제외)")
    private List<ExecutionMonthlyAmountResponse> operatingIncomePlan;

    @Schema(description = "Operating Income 월별 목록 - Act/FC (AC0051 영업외이익, AC0052 기타KPIs 제외)")
    private List<ExecutionMonthlyAmountResponse> operatingIncomeActfc;
}
