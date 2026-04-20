package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Realization 저장 요청")
public class SaveRealizationRequest {

    @NotNull
    @Schema(description = "Node Measure ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeMeasureId;

    @Schema(description = "수익화 코멘트")
    private String realizationComment;
}
