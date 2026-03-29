package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailHistoryJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialHistoryRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.MeasurePotentialHistoryQuerydslRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialHistoryQueryAdapter implements MeasurePotentialHistoryQueryPort {

    private final MeasurePotentialHistoryRepository measurePotentialHistoryRepository;
    private final MeasurePotentialHistoryQuerydslRepository measurePotentialHistoryQuerydslRepository;
    private final MeasurePotentialDetailHistoryJpaRepository measurePotentialDetailHistoryJpaRepository;

    @Override
    public Optional<Integer> findMaxVersionByMeasurePotentialId(Long measurePotentialId) {
        return measurePotentialHistoryRepository.findMaxVersionByMeasurePotentialId(measurePotentialId);
    }

    @Override
    public Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialHistoryRepository.findMaxVersionByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public List<MeasurePotentialHistory> findAllByMeasurePotentialId(Long potentialId) {
        return measurePotentialHistoryQuerydslRepository.findAllByMeasurePotentialId(potentialId);
    }

    @Override
    public List<MeasurePotentialHistory> findAllByNodeMeasureIdAndVersion(Long nodeMeasureId, Integer version) {
        return measurePotentialHistoryQuerydslRepository.findAllByNodeMeasureIdAndVersion(nodeMeasureId, version);
    }

    @Override
    public List<MeasurePotentialHistory> findAllHistoryByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialHistoryQuerydslRepository.findAllHistoryByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public Page<MeasurePotentialHistory> findHistoryByMeasurePotentialIds(Collection<Long> measurePotentialIds,
            Pageable pageable) {
        return measurePotentialHistoryQuerydslRepository.findHistoryByMeasurePotentialIds(measurePotentialIds,
                pageable);
    }

    @Override
    public List<MeasurePotentialHistory> findByIdIn(List<Long> ids) {
        return measurePotentialHistoryRepository.findAllById(ids);
    }

    @Override
    public List<MeasurePotentialDetailHistory> findDetailsByMeasurePotentialHistoryId(Long measurePotentialHistoryId) {
        return measurePotentialDetailHistoryJpaRepository.findByMeasurePotentialHistoryId(measurePotentialHistoryId);
    }

    @Override
    public List<MeasurePotentialDetailHistory> findDetailsByHistoryIds(List<Long> historyIds) {
        return measurePotentialDetailHistoryJpaRepository.findByMeasurePotentialHistoryIdIn(historyIds);
    }
}
