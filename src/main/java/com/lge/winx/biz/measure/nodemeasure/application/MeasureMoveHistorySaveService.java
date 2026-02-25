package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureMoveHistorySaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MeasureMoveHistorySaveService implements MeasureMoveHistorySaveUseCase {

    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;

    @Override
    public void saveMoveHistories(List<NodeMeasureHistoryChangeCommand> commands, String regId) {
        if (commands == null || commands.isEmpty()) {
            return;
        }
        for (NodeMeasureHistoryChangeCommand command : commands) {
            nodeMeasureHistoryCommandPort.saveChangeRecord(command, regId);
        }
    }
}
