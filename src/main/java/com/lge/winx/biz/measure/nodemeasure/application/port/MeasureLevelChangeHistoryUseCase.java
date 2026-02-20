package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * Measure 레벨(measure_level_code) 변경 UseCase.
 * node_measure 갱신 후 node_measure_history에 변경 시점 스냅샷을 적재한다.
 */
public interface MeasureLevelChangeHistoryUseCase {

    /**
     * measure 레벨을 변경하고, 변경된 레벨을 node_measure_history에 이력으로 저장한다.
     *
     * @param nodeMeasureId    node_measure.id
     * @param measureLevelCode 변경할 measure_level_code (예: 01, 02)
     */
    void changeLevel(Long nodeMeasureId, String measureLevelCode);
}
