package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "00→01 IDENTIFICATION→PLAN(IL1) 승인 요청 — Front에서 measure_id만 전달")
public class CreateIdentificationApprovalRequest {

    @NotNull
    @Schema(description = "Measure ID (node_measure.id). Front에서 measure_id만 전달.", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeMeasureId;

    @Schema(description = "승인 요청 코멘트", example = "IDENTIFICATION→PLAN(IL1) 승인 요청 사유를 입력합니다.")
    private String comment;
}
