package com.lge.winx.biz.measure.approval.persistence.port;

import java.util.Optional;

/**
 * Measure( node_measure )의 현재 레벨 코드 조회 Port
 */
public interface GetMeasureLevelCodePort {

    Optional<String> getMeasureLevelCodeByNodeMeasureId(Long nodeMeasureId);

    /** initiativeId(node_initiative_id)로 node_measure.id 조회 (IL1 요청용) */
    Optional<Long> getNodeMeasureIdByInitiativeId(Long initiativeId);
}
