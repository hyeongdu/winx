package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.ToString;

/**
 * Measure 권한(Owner) 이관 승인 요청.
 * approval_sequence_transfer_owner.mermaid: req = userId(toOwnerId), comment, measure_id_list
 */
@Getter
@ToString
@Schema(description = "Measure 권한(Owner) 이관 승인 요청")
public class CreateMeasureOwnerTransferApprovalRequest {

    @NotNull
    @Schema(description = "이관 대상 Measure Owner ID (userId)", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long toMeasureOwnerId;

    @Schema(description = "이관 사유/코멘트", example = "담당자 변경에 따른 권한 이관")
    private String comment;

    @NotEmpty(message = "measure_id_list는 비어 있을 수 없습니다.")
    @Schema(description = "권한 이관 대상 Measure ID 목록", example = "[1, 2, 3]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> measureIdList;
}
