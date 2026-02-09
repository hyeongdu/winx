package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Potential Plan 상세 1건 (연도·월별 금액)")
public class PotentialPlanDetailItemRequest {

    @Schema(description = "Potential Plan Detail ID (수정 시 기존 ID)")
    private Long potentialPlanDetailId;

    @Schema(description = "연도")
    private Integer year;

    @Schema(description = "1월~12월 금액 및 합계")
    private BigDecimal amountJan;
    private BigDecimal amountFeb;
    private BigDecimal amountMar;
    private BigDecimal amountApr;
    private BigDecimal amountMay;
    private BigDecimal amountJun;
    private BigDecimal amountJul;
    private BigDecimal amountAug;
    private BigDecimal amountSep;
    private BigDecimal amountOct;
    private BigDecimal amountNov;
    private BigDecimal amountDec;
    private BigDecimal totalAmount;
}
