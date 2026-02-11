package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "NodeMeasure year range response")
public class NodeMeasureYearRangeResponse {

    @Schema(description = "Minimum year", example = "2011")
    private Integer minYear;

    @Schema(description = "Maximum year", example = "2024")
    private Integer maxYear;
}
