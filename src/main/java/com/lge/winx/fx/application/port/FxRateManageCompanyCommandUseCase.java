package com.lge.winx.fx.application.port;

import com.lge.winx.fx.api.dto.FxRateManageCompanyCommandRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;

/**
 * FX Rate 관리 저장 UseCase (범사업/전사).
 * id 있으면 UPDATE, 없으면 INSERT. exchangeTypeCode는 01 고정.
 */
public interface FxRateManageCompanyCommandUseCase {

    FxRateManageQueryResponse saveManageRates(FxRateManageCompanyCommandRequest request);
}
