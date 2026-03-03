package com.lge.winx.biz.measure.coststructure.application.port;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;

public interface CostStructureQueryUseCase {

    CostStructureResponse getCostStructure(CostStructureSearchRequest request);
}
