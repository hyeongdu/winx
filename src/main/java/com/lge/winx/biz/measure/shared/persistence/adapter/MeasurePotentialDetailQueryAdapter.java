package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialDetailQueryAdapter implements MeasurePotentialDetailQueryPort {

    private final MeasurePotentialDetailRepository measurePotentialDetailRepository;

    @Override
    public List<MeasurePotentialDetail> findByMeasurePotentialId(Long measurePotentialId) {
        return measurePotentialDetailRepository.findByMeasurePotentialId(measurePotentialId);
    }

    @Override
    public List<MeasurePotentialDetail> findByMeasurePotentialIdIn(List<Long> potentialIds) {
        return measurePotentialDetailRepository.findByMeasurePotentialIdIn(potentialIds);
    }

    @Override
    public Optional<MeasurePotentialDetail> findById(Long id) {
        return measurePotentialDetailRepository.findById(id);
    }
}
