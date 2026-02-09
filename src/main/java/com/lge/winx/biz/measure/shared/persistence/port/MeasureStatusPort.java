package com.lge.winx.biz.measure.shared.persistence.port;

/**
 * Measure 상태 코드 반영 Port.
 * START / DROP / COMPLETED 등 measure_status_code 갱신 시 공통 사용.
 */
public interface MeasureStatusPort {

    /**
     * measure 상태 코드 반영 (node_measure.measure_status_code 갱신).
     *
     * @param nodeMeasureId     node_measure.id
     * @param measureStatusCode measure_status_code (com_code 등)
     */
    void updateMeasureStatusCode(Long nodeMeasureId, String measureStatusCode);
}
