package com.lge.winx.biz.measure.massupload.persistence.adapter;

import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * {@link MassUploadMeasureQueryPort} 구현. Measure ID(trackingId) + 사업 소속 조회.
 */
@Repository
@RequiredArgsConstructor
public class MassUploadMeasureQueryAdapter implements MassUploadMeasureQueryPort {

    private final NodeMeasureRepository nodeMeasureRepository;

    @PersistenceContext
    private EntityManager entityManager;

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

    @Override
    public Optional<NodeMeasure> findByTrackingIdAndNodeBusinessIdRefreshed(String trackingId, Long nodeBusinessId) {
        Optional<NodeMeasure> opt = findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        opt.ifPresent(entityManager::refresh);
        return opt;
    }

    @Override
    public Map<String, NodeMeasure> findByTrackingIdsInBusiness(Set<String> trackingIds, Long nodeBusinessId) {
        if (trackingIds == null || trackingIds.isEmpty() || nodeBusinessId == null) {
            return Map.of();
        }
        List<NodeMeasure> list = nodeMeasureRepository.findByTrackingIdInAndNodeBusinessId(trackingIds, nodeBusinessId);
        Map<String, NodeMeasure> out = new LinkedHashMap<>();
        for (NodeMeasure m : list) {
            if (m.getTrackingId() != null && !m.getTrackingId().isBlank()) {
                out.putIfAbsent(m.getTrackingId().trim(), m);
            }
        }
        return out;
    }
}
