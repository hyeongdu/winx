package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "연도별 월별 금액")
public class ExecutionMonthlyAmountResponse {

    @Schema(description = "연도")
    private Integer year;

    @Schema(description = "1월")
    private BigDecimal jan;

    @Schema(description = "2월")
    private BigDecimal feb;

    @Schema(description = "3월")
    private BigDecimal mar;

    @Schema(description = "4월")
    private BigDecimal apr;

    @Schema(description = "5월")
    private BigDecimal may;

    @Schema(description = "6월")
    private BigDecimal jun;

    @Schema(description = "7월")
    private BigDecimal jul;

    @Schema(description = "8월")
    private BigDecimal aug;

    @Schema(description = "9월")
    private BigDecimal sep;

    @Schema(description = "10월")
    private BigDecimal oct;

    @Schema(description = "11월")
    private BigDecimal nov;

    @Schema(description = "12월")
    private BigDecimal dec;
}
