package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialDetailHistoryCommandAdapter implements MeasurePotentialDetailHistoryCommandPort {

    private final MeasurePotentialDetailHistoryRepository measurePotentialDetailHistoryRepository;

    @Override
    public void save(MeasurePotentialDetailHistory entity) {
        measurePotentialDetailHistoryRepository.save(entity);
    }
}
