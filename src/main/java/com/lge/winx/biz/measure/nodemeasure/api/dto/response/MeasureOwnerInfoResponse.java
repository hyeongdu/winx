package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Measure Owner 부서/법인 정보")
public class MeasureOwnerInfoResponse {

    @Schema(description = "부서 코드")
    private String departmentCode;

    @Schema(description = "Legal Entity 코드")
    private String legalEntityCode;
}
