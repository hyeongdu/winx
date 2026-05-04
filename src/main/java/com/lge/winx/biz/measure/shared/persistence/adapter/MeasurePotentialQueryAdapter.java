package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialQueryAdapter implements MeasurePotentialQueryPort {

    private final MeasurePotentialRepository measurePotentialRepository;

    @Override
    public Optional<MeasurePotential> findById(Long id) {
        return measurePotentialRepository.findById(id);
    }

    @Override
    public List<MeasurePotential> findActiveByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialRepository.findByNodeMeasureIdAndIsActiveTrue(nodeMeasureId);
    }

    @Override
    public Optional<MeasurePotential> findActiveByNodeMeasureIdAndTrackingId(Long nodeMeasureId, Integer trackingId) {
        return measurePotentialRepository.findByNodeMeasureIdAndTrackingIdAndIsActiveTrue(nodeMeasureId, trackingId);
    }

    @Override
    public Optional<Integer> findMaxTrackingIdByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialRepository.findMaxTrackingIdByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public MeasurePotential save(MeasurePotential measurePotential) {
        return measurePotentialRepository.save(measurePotential);
    }
}
