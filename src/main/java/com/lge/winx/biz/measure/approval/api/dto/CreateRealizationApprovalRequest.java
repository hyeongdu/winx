package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "REALIZATION(IL4) 승인 요청 — 실현 GATE 단계")
public class CreateRealizationApprovalRequest {

    @NotNull
    @Schema(description = "승인 대상 Measure ID", example = "1")
    private Long measureId;

    @Schema(description = "승인 요청 코멘트", example = "REALIZATION(IL4) 승인 요청 사유를 입력합니다.")
    private String comment;
}
