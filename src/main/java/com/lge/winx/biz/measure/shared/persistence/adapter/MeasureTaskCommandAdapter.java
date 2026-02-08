package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTaskCommandAdapter implements MeasureTaskCommandPort {

    private final MeasureTaskRepository measureTaskRepository;

    @Override
    public MeasureTask save(MeasureTask entity) {
        return measureTaskRepository.save(entity);
    }
}
