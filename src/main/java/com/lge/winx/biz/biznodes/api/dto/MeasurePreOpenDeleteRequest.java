package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MeasurePreOpenDeleteRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;
}
