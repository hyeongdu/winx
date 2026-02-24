package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import java.util.List;

import java.util.Optional;

/**
 * node_measure_history 조회 Port.
 * 상태 변경 등 이력 스냅샷 저장 시 다음 version 산출에 사용.
 */
public interface NodeMeasureHistoryQueryPort {

    /**
     * 해당 measure의 최대 history version을 조회한다. 이력이 없으면 빈 Optional을 반환한다.
     */
    Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId);

    List<NodeMeasureHistory> findByIdIn(List<Long> ids);
}
