package com.lge.winx.biz.measure.massupload.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

    /**
     * CREATE 직후 등 {@link com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository#updateMeasureLevelCodeById}
     * 같은 벌크 갱신 뒤에는 1차 캐시가 스테일할 수 있어, 조회 후 DB에서 필드를 다시 읽어온다(refresh).
     */
    Optional<NodeMeasure> findByTrackingIdAndNodeBusinessIdRefreshed(String trackingId, Long nodeBusinessId);

    /**
     * 동일 사업 내 tracking_id 여러 건을 한 번에 조회. Mass Upload 검증에서 N+1 완화용.
     *
     * @return tracking_id → Measure (동일 id 중복 시 첫 번째)
     */
    Map<String, NodeMeasure> findByTrackingIdsInBusiness(Set<String> trackingIds, Long nodeBusinessId);
}
