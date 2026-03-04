package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DashboardCurrencyConverter {

    /**
     * 내부 계산 정밀도 정책.
     * FE 표기 반올림과 별개로, BE 계산 중 scale 폭증을 제한하기 위해 사용한다.
     */
    private static final int MUL_SCALE = 8;
    private static final int SUM_SCALE = 6;

    private final ExchangeRateQueryUseCase exchangeRateQueryUseCase;

    public RequestContext newContext(Long businessId, int year, CurrencyCode targetCurrency) {
        return new RequestContext(businessId, year, targetCurrency);
    }

    public final class RequestContext {
        private final Long businessId;
        private final int year;
        private final CurrencyCode targetCurrency;
        private final Map<CurrencyCode, List<BigDecimal>> rateCache = new HashMap<>();  // 환율 정보 캐싱해두기

        private RequestContext(Long businessId, int year, CurrencyCode targetCurrency) {
            this.businessId = businessId;
            this.year = year;
            this.targetCurrency = targetCurrency == null ? CurrencyCode.KRW : targetCurrency;
        }

        public BigDecimal sumConvertedMonthly(String sourceCurrencyCode, List<BigDecimal> monthlyValues) {
            List<BigDecimal> normalized = normalizeMonthly(monthlyValues);
            CurrencyCode sourceCurrency = normalizeSourceCurrency(sourceCurrencyCode);
            if (sourceCurrency == targetCurrency) {
                BigDecimal sameTotal = BigDecimal.ZERO;
                for (BigDecimal amount : normalized) {
                    sameTotal = sameTotal.add(amount);
                }
                return sameTotal.setScale(SUM_SCALE, RoundingMode.HALF_UP);
            }

            List<BigDecimal> rates = rateCache.computeIfAbsent(sourceCurrency, this::loadRates);
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < 12; i++) {
                BigDecimal amount = normalized.get(i);
                BigDecimal rate = rates.get(i);
                if (rate == null) {
                    throw new CustomApiException(
                            BaseErrorCode.INVALID_REQUEST,
                            "Exchange rate not found. from=" + sourceCurrency.getCode()
                                    + ", to=" + targetCurrency.getCode() + ", year=" + year + ", month=" + (i + 1));
                }
                BigDecimal converted = amount.multiply(rate).setScale(MUL_SCALE, RoundingMode.HALF_UP);
                total = total.add(converted);
            }
            return total.setScale(SUM_SCALE, RoundingMode.HALF_UP);
        }

        public List<BigDecimal> convertMonthly(String sourceCurrencyCode, List<BigDecimal> monthlyValues) {
            List<BigDecimal> normalized = normalizeMonthly(monthlyValues);
            CurrencyCode sourceCurrency = normalizeSourceCurrency(sourceCurrencyCode);
            if (sourceCurrency == targetCurrency) {
                return normalized;
            }

            List<BigDecimal> rates = rateCache.computeIfAbsent(sourceCurrency, this::loadRates);
            List<BigDecimal> converted = new ArrayList<>(12);
            for (int i = 0; i < 12; i++) {
                BigDecimal amount = normalized.get(i);
                BigDecimal rate = rates.get(i);
                if (rate == null) {
                    throw new CustomApiException(
                            BaseErrorCode.INVALID_REQUEST,
                            "Exchange rate not found. from=" + sourceCurrency.getCode()
                                    + ", to=" + targetCurrency.getCode() + ", year=" + year + ", month=" + (i + 1));
                }
                converted.add(amount.multiply(rate).setScale(MUL_SCALE, RoundingMode.HALF_UP));
            }
            return converted;
        }

        /**
         * 특정 월 1개 금액만 환산한다.
         * month1Based는 1~12 범위를 사용한다.
         */
        public BigDecimal convertAmountAtMonth(String sourceCurrencyCode, BigDecimal amount, int month1Based) {
            if (month1Based < 1 || month1Based > 12) {
                throw new CustomApiException(
                        BaseErrorCode.INVALID_REQUEST,
                        "month must be between 1 and 12. month=" + month1Based);
            }

            CurrencyCode sourceCurrency = normalizeSourceCurrency(sourceCurrencyCode);
            BigDecimal normalizedAmount = amount == null ? BigDecimal.ZERO : amount;
            if (sourceCurrency == targetCurrency) {
                return normalizedAmount;
            }

            List<BigDecimal> rates = rateCache.computeIfAbsent(sourceCurrency, this::loadRates);
            BigDecimal rate = rates.get(month1Based - 1);
            if (rate == null) {
                throw new CustomApiException(
                        BaseErrorCode.INVALID_REQUEST,
                        "Exchange rate not found. from=" + sourceCurrency.getCode()
                                + ", to=" + targetCurrency.getCode() + ", year=" + year + ", month=" + month1Based);
            }
            return normalizedAmount.multiply(rate).setScale(MUL_SCALE, RoundingMode.HALF_UP);
        }

        private List<BigDecimal> loadRates(CurrencyCode sourceCurrency) {
            ExchangeRateQueryRequest request = ExchangeRateQueryRequest.builder()
                    .nodeBusinessId(businessId)
                    .startYear(year)
                    .endYear(year)
                    .fromCurrency(sourceCurrency)
                    .toCurrency(targetCurrency)
                    .build();
            ExchangeRateQueryResponse response = exchangeRateQueryUseCase.getExchangeRates(request);
            if (response == null || response.getByYear() == null) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Exchange rate response is empty.");
            }

            ExchangeRateByYearResponse byYear = response.getByYear().stream()
                    .filter(row -> row != null && row.getYear() != null && row.getYear() == year)
                    .findFirst()
                    .orElseThrow(() -> new CustomApiException(
                            BaseErrorCode.INVALID_REQUEST,
                            "Exchange rate year not found. year=" + year + ", from=" + sourceCurrency.getCode()
                                    + ", to=" + targetCurrency.getCode()));

            return List.of(
                    byYear.getJan(), byYear.getFeb(), byYear.getMar(), byYear.getApr(),
                    byYear.getMay(), byYear.getJun(), byYear.getJul(), byYear.getAug(),
                    byYear.getSep(), byYear.getOct(), byYear.getNov(), byYear.getDec());
        }

        private CurrencyCode normalizeSourceCurrency(String sourceCurrencyCode) {
            if (sourceCurrencyCode == null || sourceCurrencyCode.isBlank()) {
                return CurrencyCode.KRW;
            }
            try {
                return CurrencyCode.fromCode(sourceCurrencyCode);
            } catch (IllegalArgumentException e) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unknown currency code: " + sourceCurrencyCode);
            }
        }

        private List<BigDecimal> normalizeMonthly(List<BigDecimal> monthlyValues) {
            List<BigDecimal> result = new ArrayList<>(12);
            for (int i = 0; i < 12; i++) {
                BigDecimal value = (monthlyValues != null && i < monthlyValues.size()) ? monthlyValues.get(i) : null;
                result.add(value == null ? BigDecimal.ZERO : value);
            }
            return result;
        }
    }
}
