package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewV2Response;
import com.lge.winx.fx.domain.enums.CurrencyCode;

public interface DashboardProgressViewV2QueryUseCase {

    ProgressViewV2Response getProgressView(
            Long businessId,
            Integer year,
            CurrencyCode currency,
            Long moduleId,
            Long workstreamId,
            Long projectId,
            Long initiativeId);
}