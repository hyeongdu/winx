package com.lge.winx.biz.measure.approval.persistence.port;

/**
 * Measure 레벨 상승 요청 Port.
 * 마지막 승인 완료 시 measure 쪽에 레벨 상승 요청 (다른 개발자가 구현 예정).
 * PLAN(01→02) 승인 완료 시에는 레벨 상승(→02) 후 IMPLEMENTATION 데이터 입력 요청.
 */
public interface MeasureLevelUpPort {

    /**
     * measure 레벨 상승 요청
     *
     * @param nodeMeasureId   node_measure.id
     * @param toMeasureLevelCode 목표 레벨 코드 (measure_level_approval.to_measure_level_code)
     */
    void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode);

    /**
     * measure에 IMPLEMENTATION 데이터 입력 요청.
     * PLAN 승인 완료(→02 IMPLEMENTATION) 시에만 호출.
     *
     * @param nodeMeasureId node_measure.id
     */
    void requestImplementationDataInput(Long nodeMeasureId);
}
