package com.lge.winx.fx.application.common;

import com.lge.winx.fx.api.dto.FxRateManageItemResponse;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.application.common.FxRateManageValidator.CurrencyPair;
import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.ExchangeRateQueryPort;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * FX Rate 관리 조회 공통 로직.
 * 4개 통화쌍(USD→KRW, EUR→KRW, KRW→USD, KRW→EUR) 연도·nodeBusinessId 기준 월별 환율 조회.
 */
@Component
@RequiredArgsConstructor
public class FxRateManageQueryReader {

    private final ExchangeRateQueryPort exchangeRateQueryPort;
    private final FxRateManageValidator fxRateManageValidator;

    /**
     * 연도·비즈니스(전사=null) 기준 4개 통화쌍 월별 환율 조회.
     */
    public FxRateManageQueryResponse getManageRates(int year, Long nodeBusinessId) {
        List<FxRateManageItemResponse> items = new ArrayList<>();
        String defaultExchangeType = FxRateManageValidator.getDefaultExchangeType();
        for (CurrencyPair pair : fxRateManageValidator.getManagedPairsOrdered()) {
            List<ExchangeRate> rates = exchangeRateQueryPort.findRatesWithFallback(
                    nodeBusinessId, year, year,
                    pair.from(), pair.to(), defaultExchangeType);
            ExchangeRate rate = rates.stream()
                    .filter(r -> r.getYear() != null && r.getYear() == year)
                    .findFirst()
                    .orElse(null);
            items.add(toItemResponse(pair.from(), pair.to(), rate, defaultExchangeType));
        }
        return FxRateManageQueryResponse.builder().items(items).build();
    }

    private static FxRateManageItemResponse toItemResponse(String fromCode, String toCode, ExchangeRate rate, String defaultExchangeType) {
        if (rate == null) {
            return FxRateManageItemResponse.builder()
                    .id(null)
                    .fromCurrencyCode(fromCode)
                    .toCurrencyCode(toCode)
                    .exchangeTypeCode(defaultExchangeType)
                    .jan(null).feb(null).mar(null).apr(null).may(null).jun(null)
                    .jul(null).aug(null).sep(null).oct(null).nov(null).dec(null)
                    .build();
        }
        return FxRateManageItemResponse.builder()
                .id(rate.getId())
                .fromCurrencyCode(rate.getFromCurrencyCode())
                .toCurrencyCode(rate.getToCurrencyCode())
                .exchangeTypeCode(rate.getExchangeTypeCode() != null ? rate.getExchangeTypeCode() : defaultExchangeType)
                .jan(rate.getJan()).feb(rate.getFeb()).mar(rate.getMar()).apr(rate.getApr())
                .may(rate.getMay()).jun(rate.getJun()).jul(rate.getJul()).aug(rate.getAug())
                .sep(rate.getSep()).oct(rate.getOct()).nov(rate.getNov()).dec(rate.getDec())
                .build();
    }

}
