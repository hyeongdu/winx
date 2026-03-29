package com.lge.winx.fx.persistence.adapter;

import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.ExchangeRateQueryPort;
import com.lge.winx.fx.persistence.repository.ExchangeRateJpaRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class ExchangeRateQueryAdapter implements ExchangeRateQueryPort {

    private final ExchangeRateJpaRepository exchangeRateJpaRepository;

    private static final String DEFAULT_EXCHANGE_TYPE = "01";

    @Override
    public List<ExchangeRate> findRatesWithFallback(
            Long nodeBusinessId,
            int startYear,
            int endYear,
            String fromCurrencyCode,
            String toCurrencyCode,
            String exchangeType) {

        String resolvedExchangeType = exchangeType != null ? exchangeType : DEFAULT_EXCHANGE_TYPE;

        log.info("FX rate query params | nodeBusinessId={} startYear={} endYear={} from={} to={} exchangeType={}",
                nodeBusinessId, startYear, endYear, fromCurrencyCode, toCurrencyCode, resolvedExchangeType);
        List<ExchangeRate> list = nodeBusinessId == null
                ? exchangeRateJpaRepository.findGlobalRates(startYear, endYear, fromCurrencyCode, toCurrencyCode, resolvedExchangeType)
                : exchangeRateJpaRepository.findRatesWithFallback(startYear, endYear, fromCurrencyCode, toCurrencyCode, resolvedExchangeType, nodeBusinessId);
        log.info("FX rate query result | rawList={}", list.stream().map(e -> "id=" + e.getId() + " year=" + e.getYear() + " from=" + e.getFromCurrencyCode() + " to=" + e.getToCurrencyCode() + " type=" + e.getExchangeTypeCode() + " bizId=" + e.getNodeBusinessId()).toList());

        // 연도별 1건만: node_business_id 있음(전용) 우선, 없음(글로벌) 후순
        Comparator<ExchangeRate> businessFirst = Comparator.comparing(
                e -> e.getNodeBusinessId() != null,
                Comparator.reverseOrder());
        List<ExchangeRate> resolved = list.stream()
                .sorted(Comparator.comparing(ExchangeRate::getYear).thenComparing(businessFirst))
                .collect(Collectors.groupingBy(ExchangeRate::getYear, Collectors.toList()))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getValue().get(0))
                .toList();
        log.info(
                "FX rate findRatesWithFallback. nodeBusinessId={}, years={}-{}, from={}, to={}, exchangeType={}, rawRowCount={}, pickedYearCount={}",
                nodeBusinessId, startYear, endYear, fromCurrencyCode, toCurrencyCode, resolvedExchangeType, list.size(), resolved.size());
        return resolved;
    }
}
