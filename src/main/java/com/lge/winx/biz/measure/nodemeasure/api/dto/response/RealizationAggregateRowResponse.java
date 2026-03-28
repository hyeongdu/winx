package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Realization 집계 row (PLAN / REALIZATION / GAP / RATE)")
public class RealizationAggregateRowResponse {

    @Schema(description = "Row type", example = "PLAN")
    private String type;

    @Schema(description = "Year total", example = "1.5")
    private String yearTotal;

    @Schema(description = "January", example = "0.1")
    private String jan;

    @Schema(description = "February", example = "0.1")
    private String feb;

    @Schema(description = "March", example = "0.1")
    private String mar;

    @Schema(description = "April", example = "0.1")
    private String apr;

    @Schema(description = "May", example = "0.1")
    private String may;

    @Schema(description = "June", example = "0.1")
    private String jun;

    @Schema(description = "July", example = "0.1")
    private String jul;

    @Schema(description = "August", example = "0.1")
    private String aug;

    @Schema(description = "September", example = "0.1")
    private String sep;

    @Schema(description = "October", example = "0.1")
    private String oct;

    @Schema(description = "November", example = "0.1")
    private String nov;

    @Schema(description = "December", example = "0.1")
    private String dec;
}
