package com.lge.winx.fx.application;

import com.lge.winx.fx.api.dto.FxRateManageBusinessCommandRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.application.common.FxRateManageCommandWriter;
import com.lge.winx.fx.application.port.FxRateManageBusinessCommandUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FxRateManageBusinessCommandService implements FxRateManageBusinessCommandUseCase {

    private final FxRateManageCommandWriter fxRateManageCommandWriter;

    @Override
    @Transactional
    public FxRateManageQueryResponse saveManageRates(FxRateManageBusinessCommandRequest request) {
        return fxRateManageCommandWriter.saveManageRates(
                request.getYear(), request.getNodeBusinessId(), request.getItems());
    }
}
