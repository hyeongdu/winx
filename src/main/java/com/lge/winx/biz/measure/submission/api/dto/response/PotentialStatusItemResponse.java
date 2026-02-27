package com.lge.winx.biz.measure.submission.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;

@Getter
@Builder
@Schema(description = "Potential 현황 아이템 응답 DTO")
public class PotentialStatusItemResponse {

    @Schema(description = "구분 (Plan, Previous Month, Act/FC, vs Plan, Vs PM 등)", example = "Plan")
    private String category;

    @Schema(description = "해당 연도 Total (예: Y2025)", example = "1.50")
    private BigDecimal yearTotal;

    @Schema(description = "1월 실적", example = "0.10")
    private BigDecimal jan;

    @Schema(description = "2월 실적", example = "0.10")
    private BigDecimal feb;

    @Schema(description = "3월 실적", example = "0.10")
    private BigDecimal mar;

    @Schema(description = "4월 실적", example = "0.10")
    private BigDecimal apr;

    @Schema(description = "5월 실적", example = "0.10")
    private BigDecimal may;

    @Schema(description = "6월 실적", example = "0.10")
    private BigDecimal jun;

    @Schema(description = "7월 실적", example = "0.10")
    private BigDecimal jul;

    @Schema(description = "8월 실적", example = "0.10")
    private BigDecimal aug;

    @Schema(description = "9월 실적", example = "0.10")
    private BigDecimal sep;

    @Schema(description = "10월 실적", example = "0.10")
    private BigDecimal oct;

    @Schema(description = "11월 실적", example = "0.10")
    private BigDecimal nov;

    @Schema(description = "12월 실적", example = "0.10")
    private BigDecimal dec;
}
