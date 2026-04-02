package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
/**
 * 패키지 내부 전용 DTO (외부에서 직접 사용하지 않음).
 */
@Schema(description = "실행 섹션 DTO")
public class ExecutionSectionResponse {

    @Schema(description = "Task 목록")
    private List<ExecutionSectionTaskResponse> tasks;

    @Schema(description = "Financial Effect 목록 (PLAN / ACTFC 행)")
    private List<RealizationRowResponse> financialEffects;

    @Schema(description = "승인 내역 목록")
    private List<ApprovalHistoryDto> approvalHistories;

    @Schema(description = "Currency 코드 (KRW, USD, EUR). 미입력 시 기존값 유지")
    private String currency;

    @Schema(description = "Operation Income 월별 목록 (Potential 월별 합, AC0052 제외)")
    private List<ExecutionMonthlyAmountResponse> operationIncome;

    @Schema(description = "GAP 월별 목록 (Potential 월별 합 - PotentialPlan 월별 합, AC0052 제외)")
    private List<ExecutionMonthlyAmountResponse> gap;
}