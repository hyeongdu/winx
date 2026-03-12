package com.lge.winx.fx.application;

import com.lge.winx.fx.api.dto.FxRateManageBusinessQueryRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.application.common.FxRateManageQueryReader;
import com.lge.winx.fx.application.port.FxRateManageBusinessQueryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FxRateManageBusinessQueryService implements FxRateManageBusinessQueryUseCase {

    private final FxRateManageQueryReader fxRateManageQueryReader;

    @Override
    public FxRateManageQueryResponse getManageRates(FxRateManageBusinessQueryRequest request) {
        return fxRateManageQueryReader.getManageRates(request.getYear(), request.getNodeBusinessId());
    }
}
