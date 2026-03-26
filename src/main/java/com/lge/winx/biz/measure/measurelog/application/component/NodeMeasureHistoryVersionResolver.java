package com.lge.winx.biz.measure.measurelog.application.component;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeMeasureHistoryVersionResolver {

    private static final String IL2_CODE = "02";

    private final NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;

    public Integer resolveVersion(NodeMeasure measure, NodeMeasureHistoryChangeCommand command) {
        if (!isVersionManagedLevel(measure) || !hasVersionTriggerFieldChanged(command)) {
            return null;
        }
        return nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(measure.getId())
                .map(v -> v + 1)
                .orElse(0);
    }

    private static boolean isVersionManagedLevel(NodeMeasure measure) {
        if (measure == null || measure.getMeasureLevelCode() == null) {
            return false;
        }
        return measure.getMeasureLevelCode().compareTo(IL2_CODE) >= 0;
    }

    private static boolean hasVersionTriggerFieldChanged(NodeMeasureHistoryChangeCommand command) {
        if (command == null) {
            return false;
        }
        return Boolean.TRUE.equals(command.getIsChangedDescription())
                || Boolean.TRUE.equals(command.getIsChangedMeasureFrequencyCode())
                || Boolean.TRUE.equals(command.getIsChangedMeasureCustomizedCode())
                || Boolean.TRUE.equals(command.getIsChangedAssumptionOfMeasure());
    }
}
