package com.lge.winx.biz.measure.potential.application.common;

import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Potential / Plan detail의 연간 합계(totalAmount)를 12개월 금액으로부터 계산한다.
 * scale 2, {@link RoundingMode#HALF_UP} — {@link PotentialDataConvertWithFx} 와 동일.
 * 12개월이 모두 null이면 합계는 {@code 0.00}.
 */
public final class PotentialMonthlyTotalUtil {

    private static final int AMOUNT_SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private PotentialMonthlyTotalUtil() {}

    /**
     * null이 아닌 월만 합산. 12개월이 모두 null이면 {@code 0.00}.
     * {@link PotentialDetailAmounts}가 null이면 null.
     */
    public static BigDecimal sumMonthly(PotentialDetailAmounts amounts) {
        if (amounts == null) {
            return null;
        }
        return sumTwelveMonths(
                amounts.getAmountJan(),
                amounts.getAmountFeb(),
                amounts.getAmountMar(),
                amounts.getAmountApr(),
                amounts.getAmountMay(),
                amounts.getAmountJun(),
                amounts.getAmountJul(),
                amounts.getAmountAug(),
                amounts.getAmountSep(),
                amounts.getAmountOct(),
                amounts.getAmountNov(),
                amounts.getAmountDec());
    }

    public static BigDecimal sumMonthly(PotentialPlanDetailSaveCommand cmd) {
        if (cmd == null) {
            return zeroScaled();
        }
        return sumTwelveMonths(
                cmd.getAmountJan(),
                cmd.getAmountFeb(),
                cmd.getAmountMar(),
                cmd.getAmountApr(),
                cmd.getAmountMay(),
                cmd.getAmountJun(),
                cmd.getAmountJul(),
                cmd.getAmountAug(),
                cmd.getAmountSep(),
                cmd.getAmountOct(),
                cmd.getAmountNov(),
                cmd.getAmountDec());
    }

    public static BigDecimal sumMonthly(MeasurePotentialPlanDetail d) {
        if (d == null) {
            return zeroScaled();
        }
        return sumTwelveMonths(
                d.getAmountJan(),
                d.getAmountFeb(),
                d.getAmountMar(),
                d.getAmountApr(),
                d.getAmountMay(),
                d.getAmountJun(),
                d.getAmountJul(),
                d.getAmountAug(),
                d.getAmountSep(),
                d.getAmountOct(),
                d.getAmountNov(),
                d.getAmountDec());
    }

    public static BigDecimal sumMonthly(MeasurePotentialDetail d) {
        if (d == null) {
            return zeroScaled();
        }
        return sumTwelveMonths(
                d.getAmountJan(),
                d.getAmountFeb(),
                d.getAmountMar(),
                d.getAmountApr(),
                d.getAmountMay(),
                d.getAmountJun(),
                d.getAmountJul(),
                d.getAmountAug(),
                d.getAmountSep(),
                d.getAmountOct(),
                d.getAmountNov(),
                d.getAmountDec());
    }

    public static BigDecimal sumMonthly(PotentialPlanDetailItemRequest req) {
        if (req == null) {
            return zeroScaled();
        }
        return sumTwelveMonths(
                req.getAmountJan(),
                req.getAmountFeb(),
                req.getAmountMar(),
                req.getAmountApr(),
                req.getAmountMay(),
                req.getAmountJun(),
                req.getAmountJul(),
                req.getAmountAug(),
                req.getAmountSep(),
                req.getAmountOct(),
                req.getAmountNov(),
                req.getAmountDec());
    }

    public static BigDecimal sumMonthly(SavePotentialExecutionItemRequest item) {
        if (item == null) {
            return zeroScaled();
        }
        return sumTwelveMonths(
                item.getAmountJan(),
                item.getAmountFeb(),
                item.getAmountMar(),
                item.getAmountApr(),
                item.getAmountMay(),
                item.getAmountJun(),
                item.getAmountJul(),
                item.getAmountAug(),
                item.getAmountSep(),
                item.getAmountOct(),
                item.getAmountNov(),
                item.getAmountDec());
    }

    private static BigDecimal zeroScaled() {
        return BigDecimal.ZERO.setScale(AMOUNT_SCALE, ROUNDING);
    }

    private static BigDecimal sumTwelveMonths(
            BigDecimal jan,
            BigDecimal feb,
            BigDecimal mar,
            BigDecimal apr,
            BigDecimal may,
            BigDecimal jun,
            BigDecimal jul,
            BigDecimal aug,
            BigDecimal sep,
            BigDecimal oct,
            BigDecimal nov,
            BigDecimal dec) {
        BigDecimal sum = BigDecimal.ZERO;
        if (jan != null) {
            sum = sum.add(jan);
        }
        if (feb != null) {
            sum = sum.add(feb);
        }
        if (mar != null) {
            sum = sum.add(mar);
        }
        if (apr != null) {
            sum = sum.add(apr);
        }
        if (may != null) {
            sum = sum.add(may);
        }
        if (jun != null) {
            sum = sum.add(jun);
        }
        if (jul != null) {
            sum = sum.add(jul);
        }
        if (aug != null) {
            sum = sum.add(aug);
        }
        if (sep != null) {
            sum = sum.add(sep);
        }
        if (oct != null) {
            sum = sum.add(oct);
        }
        if (nov != null) {
            sum = sum.add(nov);
        }
        if (dec != null) {
            sum = sum.add(dec);
        }
        return sum.setScale(AMOUNT_SCALE, ROUNDING);
    }
}
