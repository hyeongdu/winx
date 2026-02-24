package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import java.util.List;

/**
 * 노드 이동으로 인해 변경된 measure 이력을 배치로 저장한다.
 */
public interface MeasureMoveHistorySaveUseCase {
    void saveMoveHistories(List<NodeMeasureHistoryChangeCommand> commands, String regId);
}
