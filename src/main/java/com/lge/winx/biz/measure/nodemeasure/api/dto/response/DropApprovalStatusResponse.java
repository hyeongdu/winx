package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.biz.measure.approval.application.dto.MeasureDropApprovalStatusDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "해당 Measure의 DROP 승인 요청 상태 (요청 중이면 해당 건, 없으면 최근 요청 건의 상태)")
public class DropApprovalStatusResponse {

    @Schema(description = "승인 상태 코드 (00:요청, 01:승인 등). 없으면 null", example = "00")
    private String approvalStatusCode;
}
