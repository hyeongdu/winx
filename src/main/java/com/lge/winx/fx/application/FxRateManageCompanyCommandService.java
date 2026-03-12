package com.lge.winx.fx.application;

import com.lge.winx.fx.api.dto.FxRateManageCompanyCommandRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.application.common.FxRateManageCommandWriter;
import com.lge.winx.fx.application.port.FxRateManageCompanyCommandUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FxRateManageCompanyCommandService implements FxRateManageCompanyCommandUseCase {

    private final FxRateManageCommandWriter fxRateManageCommandWriter;

    @Override
    @Transactional
    public FxRateManageQueryResponse saveManageRates(FxRateManageCompanyCommandRequest request) {
        return fxRateManageCommandWriter.saveManageRates(request.getYear(), null, request.getItems());
    }
}
