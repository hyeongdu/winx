package com.lge.winx.biz.measure.coststructure.application.port;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;

public interface CostStructureAccountQueryUseCase {

    CostStructureAccountResponse getCostStructureByAccount(CostStructureAccountRequest request);
}
