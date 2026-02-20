package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * measure 상태 변경 시 node_measure_history에 변경 이력을 저장.
 */
public interface MeasureStatusChangeHistoryUseCase {

    void saveMeasureStatusChangeToHistory(Long nodeMeasureId);
}
