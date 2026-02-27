package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialPlanDetailRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialPlanDetailQueryAdapter implements MeasurePotentialPlanDetailQueryPort {

    private final MeasurePotentialPlanDetailRepository measurePotentialPlanDetailRepository;

    @Override
    public List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanId(Long measurePotentialPlanId) {
        return measurePotentialPlanDetailRepository.findByMeasurePotentialPlanId(measurePotentialPlanId);
    }

    @Override
    public List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanIdIn(List<Long> planIds) {
        return measurePotentialPlanDetailRepository.findByMeasurePotentialPlanIdIn(planIds);
    }

    @Override
    public Optional<MeasurePotentialPlanDetail> findById(Long id) {
        return measurePotentialPlanDetailRepository.findById(id);
    }
}
