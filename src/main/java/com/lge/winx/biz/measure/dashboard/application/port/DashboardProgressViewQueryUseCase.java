package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewResponse;

public interface DashboardProgressViewQueryUseCase {

    ProgressViewResponse getProgressView(
            Long businessId,
            Integer year,
            Long moduleId,
            Long workstreamId,
            Long projectId,
            Long initiativeId);
}

