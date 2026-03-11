package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskIdleResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskOverdueResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskShortfallResponse;
import com.lge.winx.fx.domain.enums.CurrencyCode;

public interface DashboardHighRiskMeasuresQueryUseCase {

    HighRiskIdleResponse getIdleMeasures(Long businessId, Integer year, Integer size);

    HighRiskShortfallResponse getShortfallMeasures(Long businessId, Integer year, CurrencyCode currency, Integer size);

    HighRiskOverdueResponse getOverdueMeasures(Long businessId, Integer year, Integer size);
}

