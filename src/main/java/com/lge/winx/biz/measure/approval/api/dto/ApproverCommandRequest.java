package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "승인자 승인 일괄 처리 요청")
public class ApproverCommandRequest {

    @NotEmpty
    @Schema(description = "승인 요청 ID 목록 (approvalId)", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> approvalIdList;

    @Schema(description = "승인 코멘트", example = "승인 코멘트를 입력합니다.")
    private String comment;
}
