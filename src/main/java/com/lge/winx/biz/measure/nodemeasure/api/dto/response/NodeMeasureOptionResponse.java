package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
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
@Schema(description = "Measure 콤보박스 옵션 응답")
public class NodeMeasureOptionResponse {

    @JsonProperty("no")
    @Schema(description = "Measure ID (no 역할)", example = "1001")
    private Long no;

    @Schema(description = "Tracking ID", example = "TRK-2025-0001")
    private String trackingId;

    @Schema(description = "Measure Name", example = "Cost Optimization")
    private String name;
}
