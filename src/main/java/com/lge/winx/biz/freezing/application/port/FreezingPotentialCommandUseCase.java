package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.req.FreezingPotentialReq;

public interface FreezingPotentialCommandUseCase {
    void save(FreezingPotentialReq req);
}
