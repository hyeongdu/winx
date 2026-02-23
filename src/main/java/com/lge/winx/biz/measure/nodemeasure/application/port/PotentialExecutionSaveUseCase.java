package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;

public interface PotentialExecutionSaveUseCase {
    void savePotentials(SavePotentialExecutionRequest request);
}
