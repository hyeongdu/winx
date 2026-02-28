package com.lge.winx.biz.measure.potential.application.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * potential/plan potential detail의 연·월별 금액 데이터 (환율 변환 입출력용).
 * measure_potential_plan_detail, measure_potential_detail 공통.
 * id는 detail PK(식별용), 변환 후에도 유지되어 List 반환 시 매핑 가능.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PotentialDetailAmounts {

    private Long id;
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
