package com.lge.winx.biz.measure.measurelog.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;

public interface MeasureUnifiedLogUseCase {

    Long createMeasureLog(Long nodeMeasureId, Long moduleId, String requesterId);

    Long createMeasureHistoryOnly(Long nodeMeasureId, Long moduleId, String requesterId);

    Long createMeasureInfoLog(Long nodeMeasureId);

    Long createMeasureInfoHistoryOnly(Long nodeMeasureId);

    Long changeMeasureStatusLog(Long nodeMeasureId);

    Long changeMeasureStatusHistoryOnly(Long nodeMeasureId);

    Long levelChangedLog(Long nodeMeasureId, String changedMeasureLevelCode);

    Long levelChangedHistoryOnly(Long nodeMeasureId, String changedMeasureLevelCode);

    Long updateMeasureInfoLogWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command);

    Long updateMeasureInfoLogWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command);

    Long updateMeasureInfoHistoryOnlyWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command);

    Long updateMeasureInfoHistoryOnlyWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command);

    Long updateMeasureInfoLogWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId);

    Long updateMeasureInfoLogWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId);

    Long updateMeasureInfoHistoryOnlyWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId);

    Long updateMeasureInfoHistoryOnlyWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId);
}
