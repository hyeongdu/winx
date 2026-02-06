package com.lge.winx.biz.measure.shared.persistence.port;

/**
 * Measure 레벨 상승 Port.
 * Application에서 분기 후 호출. 레벨 반영 / IMPLEMENTATION 데이터 입력 요청은 각각 원자 작업.
 */
public interface MeasureLevelUpPort {

    /**
     * measure 레벨 반영 (node_measure 등)
     *
     * @param nodeMeasureId      node_measure.id
     * @param toMeasureLevelCode 목표 레벨 코드 (01~04)
     */
    void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode);

    /**
     * measure에 IMPLEMENTATION 데이터 입력 요청 (01→02 PLAN 승인 완료 시만 Application에서 호출)
     *
     * @param nodeMeasureId node_measure.id
     */
    void requestImplementationDataInput(Long nodeMeasureId);

}
