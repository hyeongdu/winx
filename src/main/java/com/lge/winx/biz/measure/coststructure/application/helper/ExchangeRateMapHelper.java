package com.lge.winx.biz.measure.coststructure.application.helper;

import com.lge.winx.biz.measure.coststructure.domain.ExchangeRateByMonth;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExchangeRateMapHelper {

    private final ExchangeRateQueryUseCase exchangeRateQueryUseCase;

    /**
     * 외화 통화 코드 목록을 받아 currency별 월간 환율 맵을 반환한다.
     * 알 수 없는 통화 코드는 건너뛰고, 환율 데이터가 없으면 예외를 던진다.
     */
    public Map<String, ExchangeRateByMonth> build(Long businessId, Integer year, Set<String> foreignCurrencies) {
        Map<String, ExchangeRateByMonth> exchangeRateMap = new LinkedHashMap<>();

        for (String currencyCodeStr : foreignCurrencies) {
            CurrencyCode fromCurrency = CurrencyCode.fromCode(currencyCodeStr);
            if (fromCurrency == null) continue;

            ExchangeRateQueryResponse rateResponse = exchangeRateQueryUseCase.getExchangeRates(
                    ExchangeRateQueryRequest.builder()
                            .nodeBusinessId(businessId)
                            .startYear(year)
                            .endYear(year)
                            .fromCurrency(fromCurrency)
                            .toCurrency(CurrencyCode.KRW)
                            .build());

            if (rateResponse == null || rateResponse.getByYear() == null || rateResponse.getByYear().isEmpty()) {
                throw new CustomApiException(BaseErrorCode.EXCHANGE_RATE_YEAR_NOT_FOUND);
            }

            exchangeRateMap.put(currencyCodeStr.toUpperCase(),
                    ExchangeRateByMonth.from(rateResponse.getByYear().getFirst()));
        }

        return exchangeRateMap;
    }
}
