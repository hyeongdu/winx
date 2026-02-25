package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;

public interface NodeMeasureHistoryCommandPort {

    Long save(NodeMeasureHistoryCreateCommand command, String regId);

    Long saveChangeRecord(NodeMeasureHistoryChangeCommand command, String regId);
}
