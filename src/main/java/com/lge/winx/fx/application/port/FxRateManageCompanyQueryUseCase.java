package com.lge.winx.fx.application.port;

import com.lge.winx.fx.api.dto.FxRateManageCompanyQueryRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;

/**
 * FX Rate 관리 화면 조회 UseCase (범사업/전사).
 * <p>
 * 4개 통화쌍(USD→KRW, EUR→KRW, KRW→USD, KRW→EUR) 연도별 월별 환율.
 * </p>
 */
public interface FxRateManageCompanyQueryUseCase {

    FxRateManageQueryResponse getManageRates(FxRateManageCompanyQueryRequest request);
}
