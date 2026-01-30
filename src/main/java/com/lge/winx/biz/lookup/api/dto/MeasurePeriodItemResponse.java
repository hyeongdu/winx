package com.lge.winx.biz.lookup.api.dto;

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
@Schema(description = "Measure 기간 Lookup 항목")
public class MeasurePeriodItemResponse {

    @Schema(description = "기간 코드")
    private String cd;

    @Schema(description = "연도")
    private String year;

    @Schema(description = "시작 연도 여부 (true: start, false: end)")
    private Boolean isStartYear;
}
