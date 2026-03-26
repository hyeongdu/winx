package com.lge.winx.biz.measure.measurelog.persistence.port;

/**
 * measure_log 테이블 저장 Port.
 * approval, measure 등 여러 measure 관련 플로우에서 공통으로 사용.
 * entity는 shared, adapter는 각 기능 폴더(measurelog) 아래에 둠.
 */
public interface MeasureLogCommandPort {

    /**
     * measure 로그 등록 (measure_log)
     *
     * @param refHistoryId 참고 테이블의 history ID (measure_log_target_code에 따라 테이블 구분)
     * @param version      이력 버전을 measure_log에도 남길 때 (없으면 null)
     */
    void save(Long nodeMeasureId, String measureLevelCode, String measureLogTargetCode,
            String measureLogTypeCode, Long refHistoryId, Integer version);
}
