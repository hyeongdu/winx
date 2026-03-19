package com.lge.winx.biz.measure.coststructure.domain;

import java.math.BigDecimal;

public record MonthlyAmounts(
        BigDecimal total, BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
        BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug, BigDecimal sep,
        BigDecimal oct, BigDecimal nov, BigDecimal dec) {

    public static final MonthlyAmounts ZERO = new MonthlyAmounts(
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO);

    /** 환율을 월별로 곱해서 새 MonthlyAmounts 반환. rate가 null이면 원본 반환 */
    public MonthlyAmounts applyRate(ExchangeRateByMonth rate) {
        if (rate == null) return this;
        return new MonthlyAmounts(
                null, // total은 월별 합산으로 재계산
                multiply(jan, rate.jan()),
                multiply(feb, rate.feb()),
                multiply(mar, rate.mar()),
                multiply(apr, rate.apr()),
                multiply(may, rate.may()),
                multiply(jun, rate.jun()),
                multiply(jul, rate.jul()),
                multiply(aug, rate.aug()),
                multiply(sep, rate.sep()),
                multiply(oct, rate.oct()),
                multiply(nov, rate.nov()),
                multiply(dec, rate.dec())
        );
    }

    /** 월별 합산하여 total 재계산 */
    public MonthlyAmounts withRecalculatedTotal() {
        BigDecimal t = BigDecimal.ZERO;
        for (BigDecimal v : new BigDecimal[]{jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec}) {
            if (v != null) t = t.add(v);
        }
        return new MonthlyAmounts(t, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
    }

    private static BigDecimal multiply(BigDecimal amount, BigDecimal rate) {
        if (amount == null || rate == null) return null;
        return amount.multiply(rate);
    }
}
