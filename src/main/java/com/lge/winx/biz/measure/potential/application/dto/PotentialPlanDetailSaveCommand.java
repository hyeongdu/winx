package com.lge.winx.biz.measure.potential.application.dto;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PotentialPlanDetailSaveCommand {

    private Long potentialPlanDetailId;
    private Integer year;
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
