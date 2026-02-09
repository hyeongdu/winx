package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * Measure 상태(measure_status_code) 변경 UseCase.
 * node_measure 갱신 후 node_measure_history에 변경 시점 스냅샷을 적재한다.
 */
public interface MeasureStatusChangeUseCase {

    /**
     * measure 상태를 변경하고, 변경된 상태를 node_measure_history에 이력으로 저장한다.
     *
     * @param nodeMeasureId     node_measure.id
     * @param measureStatusCode 변경할 measure_status_code (예: DROP, COMPLETED)
     */
    void changeStatus(Long nodeMeasureId, String measureStatusCode);
}
