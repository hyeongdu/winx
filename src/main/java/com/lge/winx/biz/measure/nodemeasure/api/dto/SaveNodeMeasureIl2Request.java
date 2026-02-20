package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "IL2 저장 요청")
public class SaveNodeMeasureIl2Request {

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

    @NotNull
    @Schema(description = "Measure ID", example = "1001")
    private Long measureId;

    @Schema(description = "Measure Frequency 코드", example = "FREQ01")
    private String measureFrequencyCode;

    @Schema(description = "Measure Customized 코드", example = "CUST01")
    private String measureCustomizedCode;

    @Schema(description = "Measure 설명")
    private String description;

    @Schema(description = "Assumption of Measure")
    private String assumptionOfMeasure;
}
