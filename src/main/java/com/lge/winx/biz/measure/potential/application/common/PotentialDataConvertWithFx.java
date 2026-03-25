package com.lge.winx.biz.measure.potential.application.common;

import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.ExchangeRateQueryPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * potential/plan potential detail 금액에 환율을 적용해 변환하는 공통 컴포넌트.
 * plan_potential_detail, potential_detail 모두 동일한 월별 금액 구조로 입출력 가능.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PotentialDataConvertWithFx {

    private static final int AMOUNT_SCALE = 2;

    private final ExchangeRateQueryPort exchangeRateQueryPort;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /**
     * 월별 금액에 환율 적용한 결과 반환. (입출력 모두 PotentialDetailAmounts)
     *
     * @param amounts 변환 전 금액 (year, 12개월, totalAmount)
     * @param rate    해당 연도 환율 (null이면 1.0 적용)
     * @return 환율 적용된 금액 (totalAmount 재계산)
     */
    public PotentialDetailAmounts convert(PotentialDetailAmounts amounts, ExchangeRate rate) {
        if (amounts == null) {
            return null;
        }
        PotentialDetailAmounts out = new PotentialDetailAmounts();
        out.setId(amounts.getId());
        out.setYear(amounts.getYear());
        // 1~12월 금액에 해당 월 환율 적용
        out.setAmountJan(multiply(amounts.getAmountJan(), getMonthRate(rate, 1)));
        out.setAmountFeb(multiply(amounts.getAmountFeb(), getMonthRate(rate, 2)));
        out.setAmountMar(multiply(amounts.getAmountMar(), getMonthRate(rate, 3)));
        out.setAmountApr(multiply(amounts.getAmountApr(), getMonthRate(rate, 4)));
        out.setAmountMay(multiply(amounts.getAmountMay(), getMonthRate(rate, 5)));
        out.setAmountJun(multiply(amounts.getAmountJun(), getMonthRate(rate, 6)));
        out.setAmountJul(multiply(amounts.getAmountJul(), getMonthRate(rate, 7)));
        out.setAmountAug(multiply(amounts.getAmountAug(), getMonthRate(rate, 8)));
        out.setAmountSep(multiply(amounts.getAmountSep(), getMonthRate(rate, 9)));
        out.setAmountOct(multiply(amounts.getAmountOct(), getMonthRate(rate, 10)));
        out.setAmountNov(multiply(amounts.getAmountNov(), getMonthRate(rate, 11)));
        out.setAmountDec(multiply(amounts.getAmountDec(), getMonthRate(rate, 12)));
        // 12개월 합계 재계산
        out.setTotalAmount(sumMonthly(out));
        return out;
    }

    /** plan_potential_detail 목록 → 공통 금액 DTO 목록 (환율 미적용, convertList 입력용) */
    public List<PotentialDetailAmounts> fromPlanDetails(List<MeasurePotentialPlanDetail> details) {
        if (details == null || details.isEmpty()) {
            return new ArrayList<>();
        }
        return details.stream().map(PotentialDataConvertWithFx::fromPlanDetail).toList();
    }

    /** plan_potential_detail 엔티티 → 환율 적용된 금액 */
    public PotentialDetailAmounts toConvertedAmounts(MeasurePotentialPlanDetail detail, ExchangeRate rate) {
        return convert(fromPlanDetail(detail), rate);
    }

    /** potential_detail 엔티티 → 환율 적용된 금액 */
    public PotentialDetailAmounts toConvertedAmounts(MeasurePotentialDetail detail, ExchangeRate rate) {
        return convert(fromPotentialDetail(detail), rate);
    }

    /** plan_potential_detail 전용: 환율 적용된 SaveCommand 반환 (기존 호출부 호환) */
    public PotentialPlanDetailSaveCommand toConvertedPlanDetailCommand(MeasurePotentialPlanDetail detail, ExchangeRate rate) {
        // plan detail → 환율 적용 금액
        PotentialDetailAmounts converted = toConvertedAmounts(detail, rate);
        if (converted == null) {
            return null;
        }
        // SaveCommand에 변환 금액 세팅
        PotentialPlanDetailSaveCommand cmd = new PotentialPlanDetailSaveCommand();
        cmd.setPotentialPlanDetailId(detail.getId());
        cmd.setYear(converted.getYear());
        cmd.setAmountJan(converted.getAmountJan());
        cmd.setAmountFeb(converted.getAmountFeb());
        cmd.setAmountMar(converted.getAmountMar());
        cmd.setAmountApr(converted.getAmountApr());
        cmd.setAmountMay(converted.getAmountMay());
        cmd.setAmountJun(converted.getAmountJun());
        cmd.setAmountJul(converted.getAmountJul());
        cmd.setAmountAug(converted.getAmountAug());
        cmd.setAmountSep(converted.getAmountSep());
        cmd.setAmountOct(converted.getAmountOct());
        cmd.setAmountNov(converted.getAmountNov());
        cmd.setAmountDec(converted.getAmountDec());
        cmd.setTotalAmount(converted.getTotalAmount());
        return cmd;
    }

    /**
     * List<PotentialDetailAmounts>를 받아 환율 조회까지 내부에서 수행한 뒤, 변환된 List 반환.
     * id·year는 입력 그대로 유지, 금액만 환율 적용. (기존 단건·rate 직접 넘기는 방식은 그대로 사용 가능)
     *
     * @param inputList       변환 전 금액 목록 (id, year, 12개월 필수)
     * @param nodeBusinessId  비즈니스 ID (null이면 글로벌 환율)
     * @param fromCurrencyCode 변경 전 통화 코드
     * @param toCurrencyCode   변경 후 통화 코드
     * @return 환율 적용된 금액 목록 (id 동일, totalAmount 재계산)
     */
    public List<PotentialDetailAmounts> convertList(
            List<PotentialDetailAmounts> inputList,
            Long nodeBusinessId,
            String fromCurrencyCode,
            String toCurrencyCode) {
        if (inputList == null || inputList.isEmpty()) {
            return new ArrayList<>();
        }
        // 입력 목록에서 연도 구간 산출
        int startYear = inputList.stream().map(PotentialDetailAmounts::getYear).filter(y -> y != null).min(Integer::compareTo).orElse(0);
        int endYear = inputList.stream().map(PotentialDetailAmounts::getYear).filter(y -> y != null).max(Integer::compareTo).orElse(0);
        log.info(
                "FX convertList start. nodeBusinessId={}, yearRange={}-{}, fromCurrency={}, toCurrency={}, inputRows={}",
                nodeBusinessId, startYear, endYear, fromCurrencyCode, toCurrencyCode, inputList.size());
        // 연도·통화쌍별 환율 조회 (exchangeType null → fx adapter 기본값)
        List<ExchangeRate> rates = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear,
                fromCurrencyCode, toCurrencyCode, null);
        Map<Integer, ExchangeRate> yearToRate = rates.stream().collect(Collectors.toMap(ExchangeRate::getYear, r -> r));
        log.info(
                "FX convertList rates resolved. nodeBusinessId={}, fromCurrency={}, toCurrency={}, dbRows={}, distinctYearsWithRate={}",
                nodeBusinessId, fromCurrencyCode, toCurrencyCode, rates.size(), yearToRate.size());

        List<PotentialDetailAmounts> result = new ArrayList<>();
        Set<Integer> missingYearLogged = new HashSet<>();
        for (PotentialDetailAmounts in : inputList) {
            ExchangeRate rate = in.getYear() != null ? yearToRate.get(in.getYear()) : null;
            if (in.getYear() != null && rate == null && missingYearLogged.add(in.getYear())) {
                log.warn(
                        "FX convertList: no exchange_rate row for year {} (from={}, to={}, nodeBusinessId={}). Monthly factors default to 1.0.",
                        in.getYear(), fromCurrencyCode, toCurrencyCode, nodeBusinessId);
            }
            // 단건 환율 적용 (id 유지)
            result.add(convert(in, rate));
        }
        log.info("FX convertList done. outputRows={}", result.size());
        return result;
    }

    /** 해당 월(1~12) 환율. rate 또는 해당 월이 null이면 1 */
    public BigDecimal getMonthRate(ExchangeRate rate, int month1Based) {
        if (rate == null) {
            return BigDecimal.ONE;
        }
        return switch (month1Based) {
            case 1 -> nullToOne(rate.getJan());
            case 2 -> nullToOne(rate.getFeb());
            case 3 -> nullToOne(rate.getMar());
            case 4 -> nullToOne(rate.getApr());
            case 5 -> nullToOne(rate.getMay());
            case 6 -> nullToOne(rate.getJun());
            case 7 -> nullToOne(rate.getJul());
            case 8 -> nullToOne(rate.getAug());
            case 9 -> nullToOne(rate.getSep());
            case 10 -> nullToOne(rate.getOct());
            case 11 -> nullToOne(rate.getNov());
            case 12 -> nullToOne(rate.getDec());
            default -> BigDecimal.ONE;
        };
    }

    /** 금액 × 환율 (scale 2, HALF_UP). amount null이면 null */
    public BigDecimal multiply(BigDecimal amount, BigDecimal rate) {
        if (amount == null) {
            return null;
        }
        return amount.multiply(rate != null ? rate : BigDecimal.ONE).setScale(AMOUNT_SCALE, ROUNDING);
    }

    /** 12개월 합계 (scale 2, HALF_UP) */
    public BigDecimal sumMonthly(PotentialDetailAmounts amounts) {
        if (amounts == null) {
            return null;
        }
        BigDecimal sum = BigDecimal.ZERO;
        if (amounts.getAmountJan() != null) sum = sum.add(amounts.getAmountJan());
        if (amounts.getAmountFeb() != null) sum = sum.add(amounts.getAmountFeb());
        if (amounts.getAmountMar() != null) sum = sum.add(amounts.getAmountMar());
        if (amounts.getAmountApr() != null) sum = sum.add(amounts.getAmountApr());
        if (amounts.getAmountMay() != null) sum = sum.add(amounts.getAmountMay());
        if (amounts.getAmountJun() != null) sum = sum.add(amounts.getAmountJun());
        if (amounts.getAmountJul() != null) sum = sum.add(amounts.getAmountJul());
        if (amounts.getAmountAug() != null) sum = sum.add(amounts.getAmountAug());
        if (amounts.getAmountSep() != null) sum = sum.add(amounts.getAmountSep());
        if (amounts.getAmountOct() != null) sum = sum.add(amounts.getAmountOct());
        if (amounts.getAmountNov() != null) sum = sum.add(amounts.getAmountNov());
        if (amounts.getAmountDec() != null) sum = sum.add(amounts.getAmountDec());
        return sum.setScale(AMOUNT_SCALE, ROUNDING);
    }

    /** plan_potential_detail 엔티티 → 공통 금액 DTO */
    private static PotentialDetailAmounts fromPlanDetail(MeasurePotentialPlanDetail d) {
        if (d == null) {
            return null;
        }
        return PotentialDetailAmounts.builder()
                .id(d.getId())
                .year(d.getYear())
                .amountJan(d.getAmountJan())
                .amountFeb(d.getAmountFeb())
                .amountMar(d.getAmountMar())
                .amountApr(d.getAmountApr())
                .amountMay(d.getAmountMay())
                .amountJun(d.getAmountJun())
                .amountJul(d.getAmountJul())
                .amountAug(d.getAmountAug())
                .amountSep(d.getAmountSep())
                .amountOct(d.getAmountOct())
                .amountNov(d.getAmountNov())
                .amountDec(d.getAmountDec())
                .totalAmount(d.getTotalAmount())
                .build();
    }

    /** potential_detail 엔티티 → 공통 금액 DTO */
    private static PotentialDetailAmounts fromPotentialDetail(MeasurePotentialDetail d) {
        if (d == null) {
            return null;
        }
        return PotentialDetailAmounts.builder()
                .id(d.getId())
                .year(d.getYear())
                .amountJan(d.getAmountJan())
                .amountFeb(d.getAmountFeb())
                .amountMar(d.getAmountMar())
                .amountApr(d.getAmountApr())
                .amountMay(d.getAmountMay())
                .amountJun(d.getAmountJun())
                .amountJul(d.getAmountJul())
                .amountAug(d.getAmountAug())
                .amountSep(d.getAmountSep())
                .amountOct(d.getAmountOct())
                .amountNov(d.getAmountNov())
                .amountDec(d.getAmountDec())
                .totalAmount(d.getTotalAmount())
                .build();
    }

    /** null이면 1 반환 (환율 미존재 시 변환 없음) */
    private static BigDecimal nullToOne(BigDecimal v) {
        return v != null ? v : BigDecimal.ONE;
    }
}
