package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * Measure 레벨 상승 요청 UseCase.
 * 레벨상향 승인 완료 시 nodemeasure 쪽에서 호출.
 */
public interface MeasureLevelUpRequestUseCase {

    /**
     * measure 레벨 상승 요청
     *
     * @param nodeMeasureId      node_measure.id
     * @param toMeasureLevelCode 목표 레벨 코드 (01~04)
     */
    void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode);
}
