package com.lge.winx.biz.measure.approval.persistence.port;

import java.util.Optional;

/**
 * Measure( node_measure )의 현재 레벨 코드 조회 Port
 */
public interface GetMeasureLevelCodePort {
    Optional<String> getMeasureLevelCodeByNodeMeasureId(Long nodeMeasureId);
}
