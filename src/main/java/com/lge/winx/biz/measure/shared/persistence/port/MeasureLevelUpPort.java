package com.lge.winx.biz.measure.shared.persistence.port;

/**
 * Measure 레벨 상승 Port.
 * 레벨 반영만 담당. 상태 반영은 {@link MeasureStatusPort}, IMPLEMENTATION 데이터 입력 요청은 Service에서 처리.
 */
public interface MeasureLevelUpPort {

    /**
     * measure 레벨만 반영 (node_measure.measure_level_code 갱신).
     *
     * @param nodeMeasureId      node_measure.id
     * @param toMeasureLevelCode 목표 레벨 코드 (01~04)
     */
    void updateMeasureLevelCode(Long nodeMeasureId, String toMeasureLevelCode);
}
