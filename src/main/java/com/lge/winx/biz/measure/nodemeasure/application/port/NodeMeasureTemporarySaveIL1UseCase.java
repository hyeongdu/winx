package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryIL1Request;

public interface NodeMeasureTemporarySaveIL1UseCase {
    Long saveTemporary(SaveNodeMeasureTemporaryIL1Request request);
}
