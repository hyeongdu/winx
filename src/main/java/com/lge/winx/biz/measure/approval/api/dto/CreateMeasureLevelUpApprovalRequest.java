package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "Measure Level Up 승인 요청")
public class CreateMeasureLevelUpApprovalRequest {

    @NotNull
    @Schema(description = "승인 대상 Measure ID", example = "1")
    private Long measureId;

    @NotNull
    @Schema(description = "Measure 승인 요청 레벨 코드", example = "01 (IL0 -> IL1 상승 요청)")
    private String levelCode;


    @Schema(description = "승인 요청 코멘트", example = "레벨 상향 요청 사유를 입력합니다.")
    private String comment;
}
