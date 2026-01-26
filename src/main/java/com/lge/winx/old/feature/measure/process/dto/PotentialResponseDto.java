package com.lge.winx.old.feature.measure.process.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PotentialResponseDto {
    private Long id;
    private Integer potentialAccountId;
    private String potentialAccountName;
    private String potentialAccountNameEn;
    private Integer year;
    private BigDecimal targetAmountJan;
    private BigDecimal targetAmountFeb;
    private BigDecimal targetAmountMar;
    private BigDecimal targetAmountApr;
    private BigDecimal targetAmountMay;
    private BigDecimal targetAmountJun;
    private BigDecimal targetAmountJul;
    private BigDecimal targetAmountAug;
    private BigDecimal targetAmountSep;
    private BigDecimal targetAmountOct;
    private BigDecimal targetAmountNov;
    private BigDecimal targetAmountDec;
}

