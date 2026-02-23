package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Potential 실행 상세 1건 (연도·월별 금액)")
public class SavePotentialExecutionDetailItemRequest {

    @NotNull
    @Schema(description = "Measure Potential Detail ID", required = true)
    private Long id;

    @Schema(description = "1월 금액")
    private BigDecimal amountJan;
    @Schema(description = "2월 금액")
    private BigDecimal amountFeb;
    @Schema(description = "3월 금액")
    private BigDecimal amountMar;
    @Schema(description = "4월 금액")
    private BigDecimal amountApr;
    @Schema(description = "5월 금액")
    private BigDecimal amountMay;
    @Schema(description = "6월 금액")
    private BigDecimal amountJun;
    @Schema(description = "7월 금액")
    private BigDecimal amountJul;
    @Schema(description = "8월 금액")
    private BigDecimal amountAug;
    @Schema(description = "9월 금액")
    private BigDecimal amountSep;
    @Schema(description = "10월 금액")
    private BigDecimal amountOct;
    @Schema(description = "11월 금액")
    private BigDecimal amountNov;
    @Schema(description = "12월 금액")
    private BigDecimal amountDec;

    @Schema(description = "합계")
    private BigDecimal totalAmount;
}
