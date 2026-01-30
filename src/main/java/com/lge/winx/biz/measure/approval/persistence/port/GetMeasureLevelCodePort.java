package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import java.util.Optional;

/**
 * Measure( node_measure ) 조회 Port — 레벨 코드, initiative별 measure id, measure 상세
 */
public interface GetMeasureLevelCodePort {

    Optional<String> getMeasureLevelCodeByNodeMeasureId(Long nodeMeasureId);

    /** initiativeId(node_initiative_id)로 node_measure.id 조회 (IL1 요청용) */
    Optional<Long> getNodeMeasureIdByInitiativeId(Long initiativeId);

    /** node_measure.id로 measure 상세 조회 (IL1 fallback용, NodeMeasure → NodeMeasureDto) */
    Optional<NodeMeasureDto> getNodeMeasureById(Long nodeMeasureId);
}
