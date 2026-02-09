package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialHistoryCommandAdapter implements MeasurePotentialHistoryCommandPort {

    private final MeasurePotentialHistoryRepository measurePotentialHistoryRepository;

    @Override
    public MeasurePotentialHistory save(MeasurePotentialHistory entity) {
        return measurePotentialHistoryRepository.save(entity);
    }
}
