package com.lge.winx.biz.measure.submission.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;

@Getter
@Schema(description = "연도별 월간 금액 상세 요청 (컬럼 단위)")
public class SubmitPotentialDetailRequest {

    @Schema(description = "연도", example = "2026")
    private Integer year;

    @Schema(description = "1월", example = "0.10")
    private BigDecimal jan;

    @Schema(description = "2월", example = "0.10")
    private BigDecimal feb;

    @Schema(description = "3월", example = "0.10")
    private BigDecimal mar;

    @Schema(description = "4월", example = "0.10")
    private BigDecimal apr;

    @Schema(description = "5월", example = "0.10")
    private BigDecimal may;

    @Schema(description = "6월", example = "0.10")
    private BigDecimal jun;

    @Schema(description = "7월", example = "0.10")
    private BigDecimal jul;

    @Schema(description = "8월", example = "0.10")
    private BigDecimal aug;

    @Schema(description = "9월", example = "0.10")
    private BigDecimal sep;

    @Schema(description = "10월", example = "0.10")
    private BigDecimal oct;

    @Schema(description = "11월", example = "0.10")
    private BigDecimal nov;

    @Schema(description = "12월", example = "0.10")
    private BigDecimal dec;
}
