package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTaskQueryAdapter implements MeasureTaskQueryPort {

    private final MeasureTaskRepository measureTaskRepository;

    @Override
    public List<MeasureTask> findActiveByNodeMeasureId(Long nodeMeasureId) {
        return measureTaskRepository.findByNodeMeasureIdAndIsActiveTrue(nodeMeasureId);
    }

    @Override
    public Optional<MeasureTask> findActiveByNodeMeasureIdAndTrackingId(Long nodeMeasureId, Integer trackingId) {
        return Optional.ofNullable(
                measureTaskRepository.findByNodeMeasureIdAndTrackingIdAndIsActiveTrue(nodeMeasureId, trackingId));
    }

    @Override
    public Optional<Integer> findMaxTrackingIdByNodeMeasureId(Long nodeMeasureId) {
        return measureTaskRepository.findMaxTrackingIdByNodeMeasureId(nodeMeasureId);
    }
}
