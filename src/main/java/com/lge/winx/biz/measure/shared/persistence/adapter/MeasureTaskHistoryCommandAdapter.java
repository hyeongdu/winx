package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTaskHistoryCommandAdapter implements MeasureTaskHistoryCommandPort {

    private final MeasureTaskHistoryRepository measureTaskHistoryRepository;

    @Override
    public MeasureTaskHistory save(MeasureTaskHistory entity) {
        return measureTaskHistoryRepository.save(entity);
    }
}
