package com.lge.winx.biz.measure.measurelog.application.converter.measure;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

public interface MeasureHistoryChangeCommandConverter {

    NodeMeasureHistoryChangeCommand convert(NodeMeasure measure);
}
