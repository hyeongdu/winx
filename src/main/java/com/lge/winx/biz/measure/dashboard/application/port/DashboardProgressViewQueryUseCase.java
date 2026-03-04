package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewResponse;
import com.lge.winx.fx.domain.enums.CurrencyCode;

public interface DashboardProgressViewQueryUseCase {

    ProgressViewResponse getProgressView(
            Long businessId,
            Integer year,
            CurrencyCode currency,
            Long moduleId,
            Long workstreamId,
            Long projectId,
            Long initiativeId);
}

