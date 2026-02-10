package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;

public interface NodeMeasureIl2SaveUseCase {
    void save(SaveNodeMeasureIl2Request request);
}