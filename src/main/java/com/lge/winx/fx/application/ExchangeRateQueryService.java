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
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExchangeRateQueryService implements ExchangeRateQueryUseCase {

    private static final String KRW_CODE = CurrencyCode.KRW.getCode();
    private static final int SCALE = 4;

    private static final List<Function<ExchangeRate, BigDecimal>> MONTH_GETTERS = List.of(
            ExchangeRate::getJan, ExchangeRate::getFeb, ExchangeRate::getMar, ExchangeRate::getApr,
            ExchangeRate::getMay, ExchangeRate::getJun, ExchangeRate::getJul, ExchangeRate::getAug,
            ExchangeRate::getSep, ExchangeRate::getOct, ExchangeRate::getNov, ExchangeRate::getDec);

    private final ExchangeRateQueryPort exchangeRateQueryPort;
    private final CurrencyQueryPort currencyQueryPort;

    @Override
    public ExchangeRateQueryResponse getExchangeRates(ExchangeRateQueryRequest request) {
        String subsidiary = request.resolveSubsidiary();
        String exchangeType = request.resolveExchangeType();
        CurrencyCode from = request.getFromCurrency();
        CurrencyCode to = request.getToCurrency();
        int startYear = request.getStartYear();
        int endYear = request.getEndYear();
        Long nodeBusinessId = request.getNodeBusinessId();

        // 동일 통화면 1.0
        if (from == to) {
            List<ExchangeRateByYearResponse> same = buildSameCurrencyResponse(startYear, endYear);
            return ExchangeRateQueryResponse.builder().byYear(same).build();
        }

        // 1) 직접 from→to 조회 (Fallback: 비즈니스 → 글로벌)
        List<ExchangeRate> directRates = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, from.getCode(), to.getCode(), subsidiary, exchangeType);

        if (!directRates.isEmpty()) {
            // 누락 연도는 3단계 기본 환율(from/to to KRW → fromTo = fromDefault/toDefault)로 채움
            BigDecimal defaultFromTo = computeDefaultFromTo(from.getCode(), to.getCode());
            List<ExchangeRateByYearResponse> byYear = buildResponseFromRates(directRates, startYear, endYear, defaultFromTo, null);
            return ExchangeRateQueryResponse.builder().byYear(byYear).build();
        }

        // 2) 직접 없음 → from→KRW, to→KRW 로 cross-rate 계산 (1 from = X KRW, 1 to = Y KRW → 1 from = X/Y to)
        List<ExchangeRate> fromKrw = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, from.getCode(), KRW_CODE, subsidiary, exchangeType);
        List<ExchangeRate> toKrw = exchangeRateQueryPort.findRatesWithFallback(
                nodeBusinessId, startYear, endYear, to.getCode(), KRW_CODE, subsidiary, exchangeType);

        BigDecimal fromDefault = getDefaultRateToKrw(from.getCode());
        BigDecimal toDefault = getDefaultRateToKrw(to.getCode());

        List<ExchangeRateByYearResponse> byYear = buildCrossRateResponse(
                startYear, endYear, fromKrw, toKrw, fromDefault, toDefault);
        return ExchangeRateQueryResponse.builder().byYear(byYear).build();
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
