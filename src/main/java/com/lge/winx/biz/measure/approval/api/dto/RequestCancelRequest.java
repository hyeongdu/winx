package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "승인 요청 취소 요청 (0번째 승인자가 REQUEST 상태일 때만 가능)")
public class RequestCancelRequest {

    @NotNull
    @Schema(description = "승인 ID (measure_approval.id)", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long approvalId;

    @Schema(description = "요청 취소 코멘트")
    private String comment;
}
