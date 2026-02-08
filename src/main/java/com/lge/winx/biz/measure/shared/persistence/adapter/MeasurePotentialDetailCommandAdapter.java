package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialDetailCommandAdapter implements MeasurePotentialDetailCommandPort {

    private final MeasurePotentialDetailRepository measurePotentialDetailRepository;

    @Override
    public MeasurePotentialDetail save(MeasurePotentialDetail entity) {
        return measurePotentialDetailRepository.save(entity);
    }
}
