package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.req.FreezingOverallCreateReq;
import com.lge.winx.biz.freezing.api.dto.req.FreezingOverallUpdateTimesReq;

public interface FreezingOverallCommandUseCase {
    void createFreezingOverall(FreezingOverallCreateReq req);

    void updateTimes(Long id, FreezingOverallUpdateTimesReq req);

    void pause(Long id);

    void resume(Long id);

    void terminate(Long id);
}
