package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskPlanRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTaskPlanQueryAdapter implements MeasureTaskPlanQueryPort {

    private final MeasureTaskPlanRepository measureTaskPlanRepository;

    @Override
    public List<MeasureTaskPlan> findByNodeMeasureId(Long nodeMeasureId) {
        return measureTaskPlanRepository.findByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public List<MeasureTaskPlan> findActiveByNodeMeasureId(Long nodeMeasureId) {
        return measureTaskPlanRepository.findByNodeMeasureIdAndIsActiveTrue(nodeMeasureId);
    }
}
