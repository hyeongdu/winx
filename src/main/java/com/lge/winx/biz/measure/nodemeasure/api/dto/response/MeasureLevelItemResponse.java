package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure Level (measure_level 테이블)")
public class MeasureLevelItemResponse {

    @Schema(description = "level 코드", example = "01")
    private String code;

    @Schema(description = "Levelup Action 명", example = "IDENTIFICATION")
    private String levelupActionName;

    @Schema(description = "Gate Level 명", example = "IL1")
    private String gateLevelName;
}
