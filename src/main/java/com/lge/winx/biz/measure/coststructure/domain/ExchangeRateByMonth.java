package com.lge.winx.biz.measure.coststructure.domain;

import java.math.BigDecimal;

public record ExchangeRateByMonth(
        BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
        BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
        BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {

    /** ExchangeRateByYearResponse에서 변환 */
    public static ExchangeRateByMonth from(com.lge.winx.fx.api.dto.ExchangeRateByYearResponse r) {
        if (r == null) return null;
        return new ExchangeRateByMonth(
                r.getJan(), r.getFeb(), r.getMar(), r.getApr(),
                r.getMay(), r.getJun(), r.getJul(), r.getAug(),
                r.getSep(), r.getOct(), r.getNov(), r.getDec());
    }
}
