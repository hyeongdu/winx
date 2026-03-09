package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewResponse;
import com.lge.winx.fx.domain.enums.CurrencyCode;

public interface DashboardTargetViewQueryUseCase {

    TargetViewResponse getTargetView(
            Long businessId,
            Integer year,
            CurrencyCode currency,
            String periodType);
}

