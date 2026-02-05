package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialQueryAdapter implements MeasurePotentialQueryPort {

    private final MeasurePotentialRepository measurePotentialRepository;

    @Override
    public List<MeasurePotential> findActiveByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialRepository.findByNodeMeasureIdAndIsActiveTrue(nodeMeasureId);
    }
}
