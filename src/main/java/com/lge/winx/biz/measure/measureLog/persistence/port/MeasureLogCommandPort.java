package com.lge.winx.biz.measure.measureLog.persistence.port;

/**
 * measure_log 테이블 저장 Port.
 * approval, measure 등 여러 measure 관련 플로우에서 공통으로 사용.
 * entity는 shared, adapter는 각 기능 폴더(measureLog) 아래에 둠.
 */
public interface MeasureLogCommandPort {

    /**
     * measure 로그 등록 (measure_log)
     *
     * @param refHistoryId measure_approval_history.id 등 참조 이력 ID (nullable)
     */
    void save(Long nodeMeasureId, String measureLevelCode, String measureLogTargetCode,
            String measureLogTypeCode, Long refHistoryId);
}
