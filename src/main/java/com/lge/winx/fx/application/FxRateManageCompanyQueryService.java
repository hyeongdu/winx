package com.lge.winx.fx.application;

import com.lge.winx.fx.api.dto.FxRateManageCompanyQueryRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.application.common.FxRateManageQueryReader;
import com.lge.winx.fx.application.port.FxRateManageCompanyQueryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FxRateManageCompanyQueryService implements FxRateManageCompanyQueryUseCase {

    private final FxRateManageQueryReader fxRateManageQueryReader;

    @Override
    public FxRateManageQueryResponse getManageRates(FxRateManageCompanyQueryRequest request) {
        return fxRateManageQueryReader.getManageRates(request.getYear(), null);
    }
}
