package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * node_measure → node_measure_history (measure edit 등에서 재사용).
 * version 0 초기 이력 생성 시 사용.
 */
public interface NodeMeasureToHistoryUseCase {

    void saveVersionZero(Long nodeMeasureId);
}
