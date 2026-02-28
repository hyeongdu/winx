package com.lge.winx.fx.application;

import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.fx.persistence.entity.Currency;
import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.CurrencyQueryPort;
import com.lge.winx.fx.persistence.port.ExchangeRateQueryPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExchangeRateQueryService implements ExchangeRateQueryUseCase {

    private static final String KRW_CODE = CurrencyCode.KRW.getCode();
    /** 일반 환율 반올림 자리수 (DB와 동일) */
    private static final int SCALE = 4;
    /** 역산(1/rate) 시 소수 자리수. KRW→USD 등 작은 값이 0.0007로 몰리지 않도록 더 크게 사용 */
    private static final int INVERSION_SCALE = 8;

    private static final List<Function<ExchangeRate, BigDecimal>> MONTH_GETTERS = List.of(
            ExchangeRate::getJan, ExchangeRate::getFeb, ExchangeRate::getMar, ExchangeRate::getApr,
            ExchangeRate::getMay, ExchangeRate::getJun, ExchangeRate::getJul, ExchangeRate::getAug,
            ExchangeRate::getSep, ExchangeRate::getOct, ExchangeRate::getNov, ExchangeRate::getDec);

    private final ExchangeRateQueryPort exchangeRateQueryPort;
    private final CurrencyQueryPort currencyQueryPort;

    @Override
    public ExchangeRateQueryResponse getExchangeRates(ExchangeRateQueryRequest request) {
        CurrencyCode from = request.getFromCurrency();
        CurrencyCode to = request.getToCurrency();
        int startYear = request.getStartYear();
        int endYear = request.getEndYear();
        Long nodeBusinessId = request.getNodeBusinessId();

        log.info("[FX-RATE] request: from={}, to={}, startYear={}, endYear={}, nodeBusinessId={}",
                from.getCode(), to.getCode(), startYear, endYear, nodeBusinessId);

        // 동일 통화면 1.0
        if (from == to) {
            log.info("[FX-RATE] path: same currency → 1.0");
            List<ExchangeRateByYearResponse> same = buildSameCurrencyResponse(startYear, endYear);
            return ExchangeRateQueryResponse.builder().byYear(same).build();
        }

        // 1) 직접 from→to 조회 (Fallback: 비즈니스 → 글로벌). subsidiary/exchangeType null이면 adapter에서 HQ/TTM 처리
        List<ExchangeRate> directRates = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, from.getCode(), to.getCode(), request.getSubsidiary(), request.getExchangeType());
        log.info("[FX-RATE] step1 direct from→to: size={}, from={}, to={}", directRates.size(), from.getCode(), to.getCode());

        if (!directRates.isEmpty()) {
            log.info("[FX-RATE] path: direct from→to → return (count={})", directRates.size());
            // 누락 연도는 3단계 기본 환율(from/to to KRW → fromTo = fromDefault/toDefault)로 채움
            BigDecimal defaultFromTo = computeDefaultFromTo(from.getCode(), to.getCode());
            List<ExchangeRateByYearResponse> byYear = buildResponseFromRates(directRates, startYear, endYear, defaultFromTo, null);
            return ExchangeRateQueryResponse.builder().byYear(byYear).build();
        }

        // 2) 직접 없음 → to→from(역방향) 조회 후 역산(1/rate) 적용. DB에 역방향만 있을 때 우선 사용
        List<ExchangeRate> reverseRates = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, to.getCode(), from.getCode(), request.getSubsidiary(), request.getExchangeType());
        log.info("[FX-RATE] step2 reverse to→from: size={}, query to={}, from={}, years={}",
                reverseRates.size(), to.getCode(), from.getCode(),
                reverseRates.stream().map(ExchangeRate::getYear).toList());
        if (!reverseRates.isEmpty()) {
            log.info("[FX-RATE] path: reverse to→from (inverted) → return (count={})", reverseRates.size());
            BigDecimal defaultFromTo = computeDefaultFromTo(from.getCode(), to.getCode());
            List<ExchangeRateByYearResponse> byYear = buildResponseFromRatesInverted(reverseRates, startYear, endYear, defaultFromTo);
            return ExchangeRateQueryResponse.builder().byYear(byYear).build();
        }

        // 3) 역방향도 없음 → from→KRW, to→KRW 로 cross-rate. 단, from 또는 to가 KRW면 DB에 KRW→KRW가 없으므로 별도 처리
        log.info("[FX-RATE] step3 cross-rate: query from→KRW, to→KRW");
        List<ExchangeRate> fromKrw = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, from.getCode(), KRW_CODE, request.getSubsidiary(), request.getExchangeType());
        List<ExchangeRate> toKrw = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, to.getCode(), KRW_CODE, request.getSubsidiary(), request.getExchangeType());
        log.info("[FX-RATE] step3 fromKrw size={} (from={}→KRW), toKrw size={} (to={}→KRW), fromIsKrw={}, toIsKrw={}",
                fromKrw.size(), from.getCode(), toKrw.size(), to.getCode(), KRW_CODE.equals(from.getCode()), KRW_CODE.equals(to.getCode()));

        // from=KRW: fromKrw(KRW→KRW)는 DB에 없음. toKrw(to→KRW) 역산하면 KRW→to
        if (KRW_CODE.equals(from.getCode()) && !toKrw.isEmpty()) {
            BigDecimal defaultFromTo = computeDefaultFromTo(from.getCode(), to.getCode());
            log.info("[FX-RATE] path: cross-rate from=KRW → buildResponseFromRatesInverted(toKrw), defaultFromTo={}, toKrwYears={}",
                    defaultFromTo, toKrw.stream().map(ExchangeRate::getYear).toList());
            List<ExchangeRateByYearResponse> byYear = buildResponseFromRatesInverted(toKrw, startYear, endYear, defaultFromTo);
            log.info("[FX-RATE] result: byYear size={}, sample 2025 jan={}", byYear.size(),
                    byYear.stream().filter(y -> y.getYear() == 2025).findFirst().map(ExchangeRateByYearResponse::getJan).orElse(null));
            return ExchangeRateQueryResponse.builder().byYear(byYear).build();
        }
        // to=KRW: toKrw(KRW→KRW)는 DB에 없음. fromKrw(from→KRW) 그대로가 from→to
        if (KRW_CODE.equals(to.getCode()) && !fromKrw.isEmpty()) {
            BigDecimal defaultFromTo = computeDefaultFromTo(from.getCode(), to.getCode());
            log.info("[FX-RATE] path: cross-rate to=KRW → buildResponseFromRates(fromKrw), defaultFromTo={}", defaultFromTo);
            List<ExchangeRateByYearResponse> byYear = buildResponseFromRates(fromKrw, startYear, endYear, defaultFromTo, null);
            return ExchangeRateQueryResponse.builder().byYear(byYear).build();
        }

        log.info("[FX-RATE] path: cross-rate buildCrossRateResponse (fromKrw size={}, toKrw size={})", fromKrw.size(), toKrw.size());
        BigDecimal fromDefault = getDefaultRateToKrw(from.getCode());
        BigDecimal toDefault = getDefaultRateToKrw(to.getCode());

        List<ExchangeRateByYearResponse> byYear = buildCrossRateResponse(
                startYear, endYear, fromKrw, toKrw, fromDefault, toDefault);
        log.info("[FX-RATE] result: byYear size={}", byYear.size());
        return ExchangeRateQueryResponse.builder().byYear(byYear).build();
    }

    /** to→from 환율 리스트를 역산(1/rate)하여 from→to 연도별 응답 생성. 누락 연도/월은 defaultFromTo 사용 */
    private List<ExchangeRateByYearResponse> buildResponseFromRatesInverted(
            List<ExchangeRate> reverseRates,
            int startYear,
            int endYear,
            BigDecimal defaultFromTo) {
        Map<Integer, ExchangeRate> byYear = reverseRates.stream().collect(Collectors.toMap(ExchangeRate::getYear, e -> e));
        log.info("[FX-RATE] buildResponseFromRatesInverted: reverseRates.size={}, byYear.keys={}, defaultFromTo={}",
                reverseRates.size(), byYear.keySet(), defaultFromTo);
        for (int y = startYear; y <= endYear; y++) {
            ExchangeRate row = byYear.get(y);
            if (y == 2025 || y == 2026) {
                BigDecimal janVal = row != null ? getMonth(row, 1) : null;
                log.info("[FX-RATE] buildInverted year={} rowPresent={}, janRaw={}, invertedOrDefault={}",
                        y, row != null, janVal, row != null && janVal != null && janVal.compareTo(BigDecimal.ZERO) != 0
                                ? BigDecimal.ONE.divide(janVal, SCALE, RoundingMode.HALF_UP) : defaultFromTo);
            }
        }
        List<ExchangeRateByYearResponse> list = new ArrayList<>();
        for (int y = startYear; y <= endYear; y++) {
            ExchangeRate row = byYear.get(y);
            list.add(buildOneYearResponseInverted(y, row, defaultFromTo));
        }
        return list;
    }

    private ExchangeRateByYearResponse buildOneYearResponseInverted(int year, ExchangeRate row, BigDecimal defaultFromTo) {
        if (row == null) {
            return fullYearResponse(year, defaultFromTo);
        }
        return ExchangeRateByYearResponse.builder()
                .year(year)
                .jan(invertOrDefault(getMonth(row, 1), defaultFromTo))
                .feb(invertOrDefault(getMonth(row, 2), defaultFromTo))
                .mar(invertOrDefault(getMonth(row, 3), defaultFromTo))
                .apr(invertOrDefault(getMonth(row, 4), defaultFromTo))
                .may(invertOrDefault(getMonth(row, 5), defaultFromTo))
                .jun(invertOrDefault(getMonth(row, 6), defaultFromTo))
                .jul(invertOrDefault(getMonth(row, 7), defaultFromTo))
                .aug(invertOrDefault(getMonth(row, 8), defaultFromTo))
                .sep(invertOrDefault(getMonth(row, 9), defaultFromTo))
                .oct(invertOrDefault(getMonth(row, 10), defaultFromTo))
                .nov(invertOrDefault(getMonth(row, 11), defaultFromTo))
                .dec(invertOrDefault(getMonth(row, 12), defaultFromTo))
                .build();
    }

    /** rate가 to→from 값일 때 1/rate로 from→to 반환. null/0이면 defaultVal. 역산은 INVERSION_SCALE 사용 */
    private BigDecimal invertOrDefault(BigDecimal rate, BigDecimal defaultVal) {
        if (rate == null || rate.compareTo(BigDecimal.ZERO) == 0) {
            return defaultVal;
        }
        return BigDecimal.ONE.divide(rate, INVERSION_SCALE, RoundingMode.HALF_UP);
    }

    /** 동일 통화: 연도별 1.0 x 12개월 */
    private List<ExchangeRateByYearResponse> buildSameCurrencyResponse(int startYear, int endYear) {
        List<ExchangeRateByYearResponse> list = new ArrayList<>();
        BigDecimal one = BigDecimal.ONE.setScale(SCALE, RoundingMode.HALF_UP);
        for (int y = startYear; y <= endYear; y++) {
            list.add(ExchangeRateByYearResponse.builder()
                    .year(y)
                    .jan(one).feb(one).mar(one).apr(one).may(one).jun(one)
                    .jul(one).aug(one).sep(one).oct(one).nov(one).dec(one)
                    .build());
        }
        return list;
    }

    /** 직접 조회된 리스트로 연도별 응답 생성. 누락 연도/월은 defaultFromTo 사용 (null이면 null 유지) */
    private List<ExchangeRateByYearResponse> buildResponseFromRates(
            List<ExchangeRate> rates,
            int startYear,
            int endYear,
            BigDecimal defaultFromTo,
            BigDecimal defaultPerMonth) {
        Map<Integer, ExchangeRate> byYear = rates.stream().collect(Collectors.toMap(ExchangeRate::getYear, e -> e));
        List<ExchangeRateByYearResponse> list = new ArrayList<>();
        for (int y = startYear; y <= endYear; y++) {
            ExchangeRate row = byYear.get(y);
            list.add(buildOneYearResponse(y, row, defaultFromTo, defaultPerMonth));
        }
        return list;
    }

    private ExchangeRateByYearResponse buildOneYearResponse(
            int year,
            ExchangeRate row,
            BigDecimal defaultRate,
            BigDecimal defaultPerMonth) {
        if (row == null) {
            BigDecimal d = defaultRate != null ? defaultRate : defaultPerMonth;
            return fullYearResponse(year, d);
        }
        return ExchangeRateByYearResponse.builder()
                .year(year)
                .jan(orDefault(getMonth(row, 1), defaultPerMonth))
                .feb(orDefault(getMonth(row, 2), defaultPerMonth))
                .mar(orDefault(getMonth(row, 3), defaultPerMonth))
                .apr(orDefault(getMonth(row, 4), defaultPerMonth))
                .may(orDefault(getMonth(row, 5), defaultPerMonth))
                .jun(orDefault(getMonth(row, 6), defaultPerMonth))
                .jul(orDefault(getMonth(row, 7), defaultPerMonth))
                .aug(orDefault(getMonth(row, 8), defaultPerMonth))
                .sep(orDefault(getMonth(row, 9), defaultPerMonth))
                .oct(orDefault(getMonth(row, 10), defaultPerMonth))
                .nov(orDefault(getMonth(row, 11), defaultPerMonth))
                .dec(orDefault(getMonth(row, 12), defaultPerMonth))
                .build();
    }

    private BigDecimal getMonth(ExchangeRate e, int month1Based) {
        if (month1Based < 1 || month1Based > 12) return null;
        return MONTH_GETTERS.get(month1Based - 1).apply(e);
    }

    private static BigDecimal orDefault(BigDecimal value, BigDecimal defaultVal) {
        return value != null ? value : defaultVal;
    }

    private static ExchangeRateByYearResponse fullYearResponse(int year, BigDecimal rate) {
        return ExchangeRateByYearResponse.builder()
                .year(year)
                .jan(rate).feb(rate).mar(rate).apr(rate).may(rate).jun(rate)
                .jul(rate).aug(rate).sep(rate).oct(rate).nov(rate).dec(rate)
                .build();
    }

    /** from→KRW, to→KRW 기반 cross-rate 연도별 응답 (없는 연도/월은 default from/to KRW 비율) */
    private List<ExchangeRateByYearResponse> buildCrossRateResponse(
            int startYear,
            int endYear,
            List<ExchangeRate> fromKrw,
            List<ExchangeRate> toKrw,
            BigDecimal fromDefaultToKrw,
            BigDecimal toDefaultToKrw) {

        Map<Integer, ExchangeRate> fromByYear = fromKrw.stream().collect(Collectors.toMap(ExchangeRate::getYear, e -> e));
        Map<Integer, ExchangeRate> toByYear = toKrw.stream().collect(Collectors.toMap(ExchangeRate::getYear, e -> e));

        BigDecimal defaultFromTo = null;
        if (fromDefaultToKrw != null && toDefaultToKrw != null && toDefaultToKrw.compareTo(BigDecimal.ZERO) != 0) {
            defaultFromTo = fromDefaultToKrw.divide(toDefaultToKrw, SCALE, RoundingMode.HALF_UP);
        }

        List<ExchangeRateByYearResponse> list = new ArrayList<>();
        for (int y = startYear; y <= endYear; y++) {
            ExchangeRate f = fromByYear.get(y);
            ExchangeRate t = toByYear.get(y);
            List<BigDecimal> months = new ArrayList<>(12);
            for (int m = 1; m <= 12; m++) {
                BigDecimal fm = f != null ? getMonth(f, m) : null;
                BigDecimal tm = t != null ? getMonth(t, m) : null;
                if (fm != null && tm != null && tm.compareTo(BigDecimal.ZERO) != 0) {
                    months.add(fm.divide(tm, SCALE, RoundingMode.HALF_UP));
                } else {
                    months.add(defaultFromTo);
                }
            }
            list.add(ExchangeRateByYearResponse.builder()
                    .year(y)
                    .jan(months.get(0)).feb(months.get(1)).mar(months.get(2)).apr(months.get(3))
                    .may(months.get(4)).jun(months.get(5)).jul(months.get(6)).aug(months.get(7))
                    .sep(months.get(8)).oct(months.get(9)).nov(months.get(10)).dec(months.get(11))
                    .build());
        }
        return list;
    }

    /** 통화의 기본 환율(1 해당통화 = X KRW). 없으면 null */
    private BigDecimal getDefaultRateToKrw(String currencyCode) {
        if (KRW_CODE.equals(currencyCode)) {
            return BigDecimal.ONE;
        }
        return currencyQueryPort.findByCode(currencyCode)
                .map(Currency::getDefaultExchangeRate)
                .orElse(null);
    }

    /** 3단계 Fallback: 1 from = X KRW, 1 to = Y KRW → 1 from = X/Y to. 없으면 null */
    private BigDecimal computeDefaultFromTo(String fromCode, String toCode) {
        BigDecimal fromKrw = getDefaultRateToKrw(fromCode);
        BigDecimal toKrw = getDefaultRateToKrw(toCode);
        if (fromKrw == null || toKrw == null || toKrw.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return fromKrw.divide(toKrw, SCALE, RoundingMode.HALF_UP);
    }
}
