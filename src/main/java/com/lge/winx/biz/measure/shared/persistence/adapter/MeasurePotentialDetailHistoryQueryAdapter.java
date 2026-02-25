package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailHistoryJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialDetailHistoryQueryAdapter implements MeasurePotentialDetailHistoryQueryPort {

    private final MeasurePotentialDetailHistoryJpaRepository repository;

    @Override
    public List<MeasurePotentialDetailHistory> findByMeasurePotentialHistoryIdIn(
            List<Long> measurePotentialHistoryIds) {
        return repository.findByMeasurePotentialHistoryIdIn(measurePotentialHistoryIds);
    }
}
