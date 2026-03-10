package com.lge.winx.biz.measure.massupload.persistence.adapter;

import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * {@link MassUploadMeasureQueryPort} 구현. Measure ID(trackingId) + 사업 소속 조회.
 */
@Repository
@RequiredArgsConstructor
public class MassUploadMeasureQueryAdapter implements MassUploadMeasureQueryPort {

    private final NodeMeasureRepository nodeMeasureRepository;

    @Override
    public Optional<NodeMeasure> findByTrackingId(String trackingId) {
        if (trackingId == null || trackingId.isBlank()) {
            return Optional.empty();
        }
        return nodeMeasureRepository.findByTrackingId(trackingId);
    }

    @Override
    public Optional<NodeMeasure> findByTrackingIdAndNodeBusinessId(String trackingId, Long nodeBusinessId) {
        if (trackingId == null || trackingId.isBlank() || nodeBusinessId == null) {
            return Optional.empty();
        }
        return nodeMeasureRepository.findByTrackingId(trackingId)
                .filter(m -> nodeBusinessId.equals(m.getNodeBusinessId()));
    }
}
