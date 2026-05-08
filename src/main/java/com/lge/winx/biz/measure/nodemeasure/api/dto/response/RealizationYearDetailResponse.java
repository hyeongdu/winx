package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "연도별 월간 집계 상세")
public class RealizationYearDetailResponse {

    @Schema(description = "연도", example = "2025")
    private Integer year;

    @Schema(description = "연간 합계", example = "1.5")
    private String yearTotal;

    @Schema(description = "1월", example = "0.1")
    private String jan;

    @Schema(description = "2월", example = "0.1")
    private String feb;

    @Schema(description = "3월", example = "0.1")
    private String mar;

    @Schema(description = "4월", example = "0.1")
    private String apr;

    @Schema(description = "5월", example = "0.1")
    private String may;

    @Schema(description = "6월", example = "0.1")
    private String jun;

    @Schema(description = "7월", example = "0.1")
    private String jul;

    @Schema(description = "8월", example = "0.1")
    private String aug;

    @Schema(description = "9월", example = "0.1")
    private String sep;

    @Schema(description = "10월", example = "0.1")
    private String oct;

    @Schema(description = "11월", example = "0.1")
    private String nov;

    @Schema(description = "12월", example = "0.1")
    private String dec;
}
