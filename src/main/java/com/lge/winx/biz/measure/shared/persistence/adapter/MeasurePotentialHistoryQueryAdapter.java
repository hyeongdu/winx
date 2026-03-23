package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialHistoryRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.MeasurePotentialHistoryQuerydslRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.querydsl.core.Tuple;
import java.util.Collection;
import java.util.Optional;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialHistoryQueryAdapter implements MeasurePotentialHistoryQueryPort {

    private final MeasurePotentialHistoryRepository measurePotentialHistoryRepository;
    private final MeasurePotentialHistoryQuerydslRepository measurePotentialHistoryQuerydslRepository;

    @Override
    public Optional<Integer> findMaxVersionByMeasurePotentialId(Long measurePotentialId) {
        return measurePotentialHistoryRepository.findMaxVersionByMeasurePotentialId(measurePotentialId);
    }

    @Override
    public Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialHistoryRepository.findMaxVersionByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public Page<Tuple> findHistoryWithDetailByMeasurePotentialIds(Collection<Long> measurePotentialIds,
            Pageable pageable) {
        return measurePotentialHistoryQuerydslRepository.findHistoryWithDetailByMeasurePotentialIds(measurePotentialIds,
                pageable);
    }

    @Override
    public List<MeasurePotentialHistory> findByIdIn(List<Long> ids) {
        return measurePotentialHistoryRepository.findAllById(ids);
    }
}
