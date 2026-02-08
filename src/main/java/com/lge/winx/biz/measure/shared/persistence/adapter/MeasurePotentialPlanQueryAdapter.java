package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialPlanRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialPlanQueryAdapter implements MeasurePotentialPlanQueryPort {

    private final MeasurePotentialPlanRepository measurePotentialPlanRepository;

    @Override
    public List<MeasurePotentialPlan> findByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialPlanRepository.findByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public List<MeasurePotentialPlan> findActiveByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialPlanRepository.findByNodeMeasureIdAndIsActiveTrue(nodeMeasureId);
    }
}
