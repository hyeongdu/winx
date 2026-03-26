package com.lge.winx.biz.measure.measurelog.application.converter.measure;

import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureHistoryChangeCommandFactory;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MeasureLevelChangedHistoryConverter {

    private final NodeMeasureHistoryChangeCommandFactory nodeMeasureHistoryChangeCommandFactory;

    public NodeMeasureHistoryChangeCommand convert(NodeMeasure measure, String changedMeasureLevelCode) {
        NodeMeasureHistoryChangeCommand command = nodeMeasureHistoryChangeCommandFactory.fromWithContext(measure);
        command.setMeasureLevelCode(changedMeasureLevelCode);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CHANGE_LEVEL_STATUS.getCode());
        command.setIsChangedMeasureLevelCode(true);
        return command;
    }
}
