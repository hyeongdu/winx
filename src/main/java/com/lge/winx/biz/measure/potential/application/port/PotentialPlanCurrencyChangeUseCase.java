package com.lge.winx.biz.measure.potential.application.port;

import com.lge.winx.fx.domain.enums.CurrencyCode;

/**
 * 통화 변경 시 <b>plan_potential</b>(measure_potential_plan / measure_potential_plan_detail)만 환율 적용하여 업데이트하는 UseCase.
 * measure_potential 테이블·이력은 {@link PotentialCurrencyChangeUseCase} 등 별도 UseCase에서 처리.
 */
public interface PotentialPlanCurrencyChangeUseCase {

    /**
     * @param nodeMeasureId  measure ID
     * @param nodeBusinessId node business ID
     * @param fromCurrency   변경 전 통화
     * @param toCurrency     변경 후 통화
     */
    void applyPlanCurrencyChange(Long nodeMeasureId, Long nodeBusinessId, CurrencyCode fromCurrency, CurrencyCode toCurrency);
}
