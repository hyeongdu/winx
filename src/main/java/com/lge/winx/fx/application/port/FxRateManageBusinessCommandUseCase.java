package com.lge.winx.fx.application.port;

import com.lge.winx.fx.api.dto.FxRateManageBusinessCommandRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;

/**
 * FX Rate 관리 저장 UseCase (해당 사업).
 * id 있으면 UPDATE, 없으면 INSERT. exchangeTypeCode는 01 고정.
 */
public interface FxRateManageBusinessCommandUseCase {

    FxRateManageQueryResponse saveManageRates(FxRateManageBusinessCommandRequest request);
}
