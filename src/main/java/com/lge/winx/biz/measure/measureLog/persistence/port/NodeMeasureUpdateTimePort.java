package com.lge.winx.biz.measure.measureLog.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureUpdateTime;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * node_measure_update_time 테이블 조회/갱신 Port.
 * 메저 업데이트 일시 추적 (prev_upd_dtm, current_upd_dtm).
 */
public interface NodeMeasureUpdateTimePort {

    /**
     * node_measure_id로 업데이트 일시 조회
     */
    Optional<NodeMeasureUpdateTime> findByNodeMeasureId(Long nodeMeasureId);

    /**
     * 현재 업데이트 일시 반영 (있으면 prev ← current, current ← currentUpdDtm / 없으면 신규 등록)
     */
    void updateTime(Long nodeMeasureId);
}
