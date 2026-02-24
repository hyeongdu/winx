package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import java.util.List;

/**
 * node_measure_history 조회 Port.
 * 상태 변경 등 이력 스냅샷 저장 시 다음 version 산출에 사용.
 */
public interface NodeMeasureHistoryQueryPort {

    /**
     * 해당 measure의 다음 history version (기존 최대 version + 1, 이력 없으면 0).
     */
    int getNextVersion(Long nodeMeasureId);

    List<NodeMeasureHistory> findByIdIn(List<Long> ids);
}
