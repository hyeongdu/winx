package com.lge.winx.biz.measure.potential.application.port;

import com.lge.winx.fx.domain.enums.CurrencyCode;

/**
 * IL2 이상 measure 임시저장 시 통화(currency)가 변경된 경우 호출하는 UseCase.
 * <ul>
 *   <li>measure_potential 수정 및 measure_potential 이력 관리 수행.</li>
 * </ul>
 */
public interface PotentialCurrencyChangeUseCase {

    /**
     * 통화 변경 시 potential plan 반영 후 potential 수정 및 이력 관리.
     *
     * @param nodeMeasureId  measure ID
     * @param nodeBusinessId node business ID
     * @param fromCurrency   변경 전 통화
     * @param toCurrency     변경 후 통화
     */
    void applyCurrencyChange(Long nodeMeasureId, Long nodeBusinessId, CurrencyCode fromCurrency, CurrencyCode toCurrency);
}
