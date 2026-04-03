package com.lge.winx.biz.measure.shared.persistence.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AnnualPotentialDto {
    private Long nodeMeasureId;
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
}
