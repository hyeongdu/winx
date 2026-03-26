package com.lge.winx.biz.measure.measurelog.application.converter.measure;

import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureHistoryChangeCommandFactory;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MeasureStatusChangeHistoryConverter implements MeasureHistoryChangeCommandConverter {

    private final NodeMeasureHistoryChangeCommandFactory nodeMeasureHistoryChangeCommandFactory;

    @Override
    public NodeMeasureHistoryChangeCommand convert(NodeMeasure measure) {
        NodeMeasureHistoryChangeCommand command = nodeMeasureHistoryChangeCommandFactory.fromWithContext(measure);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CHANGE_STATUS.getCode());
        command.setIsChangedMeasureStatusCode(true);
        return command;
    }
}
