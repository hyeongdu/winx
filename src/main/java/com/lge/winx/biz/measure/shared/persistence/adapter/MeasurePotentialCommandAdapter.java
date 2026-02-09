package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialCommandAdapter implements MeasurePotentialCommandPort {

    private final MeasurePotentialRepository measurePotentialRepository;

    @Override
    public MeasurePotential save(MeasurePotential entity) {
        return measurePotentialRepository.save(entity);
    }
}
