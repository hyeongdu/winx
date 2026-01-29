package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "Measure 권한(Owner) 이관 승인 요청")
public class CreateMeasureOwnerTransferApprovalRequest {

    @NotNull
    @Schema(description = "승인 대상 Measure ID", example = "1")
    private Long measureId;

    @NotNull
    @Schema(description = "이관 전 Owner ID", example = "100")
    private Long fromOwnerId;

    @NotNull
    @Schema(description = "이관 대상 Owner ID", example = "200")
    private Long toOwnerId;

    @Schema(description = "이관 사유", example = "담당자 변경에 따른 권한 이관")
    private String transferReason;
}
