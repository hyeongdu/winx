package com.lge.winx.fx.persistence.port;

import com.lge.winx.fx.persistence.entity.ExchangeRate;
import java.util.List;

/**
 * 환율 조회 Port.
 * Fallback: 특정 비즈니스 → 글로벌(node_business_id IS NULL).
 */
public interface ExchangeRateQueryPort {

    /**
     * 연도 구간·통화쌍별 환율 조회 (비즈니스 우선, 없으면 글로벌).
     * 연도별 1건씩 반환 (우선순위 적용 후).
     *
     * @param nodeBusinessId null이면 글로벌만
     * @param subsidiary    null이면 HQ (호출 전 resolve)
     * @param exchangeType  null이면 TTM (호출 전 resolve)
     */
    List<ExchangeRate> findRatesWithFallback(
            Long nodeBusinessId,
            int startYear,
            int endYear,
            String fromCurrencyCode,
            String toCurrencyCode,
            String subsidiary,
            String exchangeType);
}
