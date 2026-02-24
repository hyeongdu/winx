package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import java.util.List;

public interface NodeMeasureHistoryCommandPort {

    Long save(NodeMeasureHistoryCreateCommand command, String regId);

    Long saveChangeRecord(NodeMeasureHistoryChangeCommand command, String regId);

    void saveChangeRecords(List<NodeMeasureHistoryChangeCommand> commands, String regId);
}
