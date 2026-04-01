package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;

public interface FreezingPotentialCurrentQueryUseCase {
    FreezingPotentialHistoryRes getCurrent(Long nodeBusinessId);
}
