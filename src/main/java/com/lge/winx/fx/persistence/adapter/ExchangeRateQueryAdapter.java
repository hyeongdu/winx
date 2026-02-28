package com.lge.winx.fx.persistence.adapter;

import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.ExchangeRateQueryPort;
import com.lge.winx.fx.persistence.repository.ExchangeRateJpaRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ExchangeRateQueryAdapter implements ExchangeRateQueryPort {

    private final ExchangeRateJpaRepository exchangeRateJpaRepository;

    private static final String DEFAULT_SUBSIDIARY = "HQ";
    private static final String DEFAULT_EXCHANGE_TYPE = "TTM";

    @Override
    public List<ExchangeRate> findRatesWithFallback(
            Long nodeBusinessId,
            int startYear,
            int endYear,
            String fromCurrencyCode,
            String toCurrencyCode,
            String subsidiary,
            String exchangeType) {

        String resolvedSubsidiary = subsidiary != null ? subsidiary : DEFAULT_SUBSIDIARY;
        String resolvedExchangeType = exchangeType != null ? exchangeType : DEFAULT_EXCHANGE_TYPE;

        List<ExchangeRate> list = nodeBusinessId == null
                ? exchangeRateJpaRepository.findGlobalRates(startYear, endYear, fromCurrencyCode, toCurrencyCode, resolvedSubsidiary, resolvedExchangeType)
                : exchangeRateJpaRepository.findRatesWithFallback(startYear, endYear, fromCurrencyCode, toCurrencyCode, resolvedSubsidiary, resolvedExchangeType, nodeBusinessId);

        // 연도별 1건만: node_business_id 있음(전용) 우선, 없음(글로벌) 후순
        Comparator<ExchangeRate> businessFirst = Comparator.comparing(
                e -> e.getNodeBusinessId() != null,
                Comparator.reverseOrder());
        return list.stream()
                .sorted(Comparator.comparing(ExchangeRate::getYear).thenComparing(businessFirst))
                .collect(Collectors.groupingBy(ExchangeRate::getYear, Collectors.toList()))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getValue().get(0))
                .toList();
    }
}
