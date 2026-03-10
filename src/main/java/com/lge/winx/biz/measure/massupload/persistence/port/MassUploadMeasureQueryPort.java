package com.lge.winx.biz.measure.massupload.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

import java.util.Optional;

/**
 * Mass Upload 검증·적용 시 Measure 조회 Port.
 */
public interface MassUploadMeasureQueryPort {

    /**
     * trackingId에 해당하는 Measure 조회. (검증 시 존재 여부·nodeBusinessId 비교용)
     *
     * @param trackingId node_measure.tracking_id
     * @return 있으면 Optional.of(measure), 없으면 empty
     */
    Optional<NodeMeasure> findByTrackingId(String trackingId);

    /**
     * trackingId + nodeBusinessId로 조회. 소속 일치할 때만 반환.
     */
    Optional<NodeMeasure> findByTrackingIdAndNodeBusinessId(String trackingId, Long nodeBusinessId);
}
