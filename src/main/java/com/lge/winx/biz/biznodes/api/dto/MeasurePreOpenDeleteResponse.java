package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MeasurePreOpenDeleteResponse {

    @Schema(description = "비활성화된 Measure 건수", example = "25")
    private final int deletedCount;
}
