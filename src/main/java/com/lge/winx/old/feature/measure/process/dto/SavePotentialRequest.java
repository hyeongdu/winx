package com.lge.winx.old.feature.measure.process.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SavePotentialRequest {
    private Long measureId;
    private Integer year;
    private List<PotentialData> potentials;

    @Getter
    @Setter
    public static class PotentialData {
        private Integer potentialAccountId;
        private String potentialAccountName; // ETC 선택 시 사용자 입력 계정명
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
}

