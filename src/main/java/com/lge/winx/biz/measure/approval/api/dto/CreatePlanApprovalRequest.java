package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
@Schema(description = "01→02 PLAN→IMPLEMENTATION(IL2) 승인 요청 — 상세 계획 GATE (measureId, measure plan info, task plan, potential plan, comment)")
public class CreatePlanApprovalRequest {

    @NotNull
    @Schema(description = "승인 대상 Measure ID (NodeMeasure 참조)", example = "1")
    private Long measureId;

    @Schema(description = "Measure Plan ID (수정 시 기존 ID)")
    private Long measurePlanId;

    @Schema(description = "설명 (measure plan description)")
    private String description;

    @Schema(description = "Measure 계정 코드 (measure_account_code)", example = "AC01")
    private String measureAccountCode;

    @Schema(description = "Measure 주기 코드 (measure_frequency_code)", example = "MF01")
    private String measureFrequencyCode;

    @Schema(description = "Measure 맞춤 코드 (measure_customized_code)", example = "MC01")
    private String measureCustomizedCode;

    @Schema(description = "Measure assumption (assumption_of_measure)")
    private String assumptionOfMeasure;

    @Schema(description = "Task Plan 목록")
    private List<TaskPlanItemResponse> taskPlanList;

    @Schema(description = "Potential Plan 목록")
    private List<PotentialPlanItemResponse> potentialPlanList;

    @Schema(description = "승인 요청 코멘트", example = "PLAN→IMPLEMENTATION(IL2) 승인 요청 사유를 입력합니다.")
    private String comment;
}
