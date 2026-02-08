package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * measure 소유자(measure_owner_id) 변경 시 node_measure_history에 이력 저장.
 */
public interface MeasureOwnerChangeHistoryUseCase {

    void saveMeasureOwnerChangeToHistory(Long nodeMeasureId);
}
