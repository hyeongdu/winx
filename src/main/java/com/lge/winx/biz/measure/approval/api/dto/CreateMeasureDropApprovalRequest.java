package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "Measure 폐기(drop) 승인 요청")
public class CreateMeasureDropApprovalRequest {

    @NotNull
    @Schema(description = "승인 대상 Measure ID", example = "1")
    private Long measureId;

    @Schema(description = "폐기 사유", example = "프로젝트 종료로 인한 폐기")
    private String dropReason;
}
