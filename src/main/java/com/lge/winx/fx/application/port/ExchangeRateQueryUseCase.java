package com.lge.winx.fx.application.port;

import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;

/**
 * 환율 조회 UseCase.
 * <p>
 * 연도별·월별 환율 반환. Fallback: 비즈니스 전용 → 글로벌 → 통화 기본 환율(to KRW).
 * 직접 from→to 없으면 from→KRW→to 로 계산.
 * </p>
 */
public interface ExchangeRateQueryUseCase {

    ExchangeRateQueryResponse getExchangeRates(ExchangeRateQueryRequest request);
}
