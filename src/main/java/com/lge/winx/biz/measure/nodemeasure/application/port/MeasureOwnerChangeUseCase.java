package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * Measure 소유자(measure_owner_id) 변경 UseCase.
 * node_measure 갱신 후 node_measure_history에 변경 이력을 적재한다.
 */
public interface MeasureOwnerChangeUseCase {

    /**
     * measure 소유자를 변경하고, 변경 이력을 node_measure_history에 저장한다.
     *
     * @param nodeMeasureId node_measure.id
     * @param toOwnerId     변경할 measure_owner_id
     */
    void changeMeasureOwner(Long nodeMeasureId, Long toOwnerId);
}
