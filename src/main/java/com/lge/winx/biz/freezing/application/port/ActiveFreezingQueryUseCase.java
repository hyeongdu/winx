package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.response.FreezingOverallResponse;

public interface ActiveFreezingQueryUseCase {
    FreezingOverallResponse getActiveFreezingOverall(Long businessId);
}
