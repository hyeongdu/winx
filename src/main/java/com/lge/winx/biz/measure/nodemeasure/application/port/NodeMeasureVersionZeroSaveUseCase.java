package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * node_measure → node_measure_history version 0 초기 이력 생성.
 */
public interface NodeMeasureVersionZeroSaveUseCase {

    void saveVersionZero(Long nodeMeasureId);
}
