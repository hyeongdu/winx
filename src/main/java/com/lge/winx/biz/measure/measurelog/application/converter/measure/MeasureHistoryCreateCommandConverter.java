package com.lge.winx.biz.measure.measurelog.application.converter.measure;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

public interface MeasureHistoryCreateCommandConverter {

    NodeMeasureHistoryCreateCommand convert(NodeMeasure measure);
}
