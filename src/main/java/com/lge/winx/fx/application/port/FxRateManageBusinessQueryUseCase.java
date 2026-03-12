package com.lge.winx.fx.application.port;

import com.lge.winx.fx.api.dto.FxRateManageBusinessQueryRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;

/**
 * FX Rate 관리 화면 조회 UseCase (해당 사업).
 * <p>
 * 4개 통화쌍(USD→KRW, EUR→KRW, KRW→USD, KRW→EUR) 연도별 월별 환율. 해당 사업 없으면 전사 fallback.
 * </p>
 */
public interface FxRateManageBusinessQueryUseCase {

    FxRateManageQueryResponse getManageRates(FxRateManageBusinessQueryRequest request);
}
