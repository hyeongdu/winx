package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure 승인 상태 정보")
public class MeasureApprovalStatusResponse {

    @Schema(description = "승인 상태 코드 (승인 요청이 없으면 null)")
    private String approvalStatusCode;

    @Schema(description = "현재 Measure 레벨 코드")
    private String nowMeasureLevelCode;

    @Schema(description = "승인 대상 다음 Measure 레벨 코드 (승인 요청이 없으면 null)")
    private String toMeasureLevelCode;
}
