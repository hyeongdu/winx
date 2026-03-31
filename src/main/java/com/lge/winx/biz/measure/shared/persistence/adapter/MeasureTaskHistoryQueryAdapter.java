package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskHistoryRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTaskHistoryQueryAdapter implements MeasureTaskHistoryQueryPort {

    private final MeasureTaskHistoryRepository measureTaskHistoryRepository;

    @Override
    public Page<MeasureTaskHistory> findByMeasureTaskIds(Collection<Long> measureTaskIds, Pageable pageable) {
        return measureTaskHistoryRepository.findByMeasureTaskIdInOrderByVersionAsc(measureTaskIds, pageable);
    }

    @Override
    public Page<MeasureTaskHistory> findChangedByMeasureTaskIds(Collection<Long> measureTaskIds, Pageable pageable) {
        return measureTaskHistoryRepository.findByMeasureTaskIdInAndIsChangedTrueOrderByVersionDescIdAsc(
                measureTaskIds, pageable);
    }

    @Override
    public Optional<Integer> findMaxVersionByMeasureTaskId(Long measureTaskId) {
        return measureTaskHistoryRepository.findMaxVersionByMeasureTaskId(measureTaskId);
    }

    @Override
    public Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId) {
        return measureTaskHistoryRepository.findMaxVersionByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public List<MeasureTaskHistory> findByIdIn(List<Long> ids) {
        return measureTaskHistoryRepository.findAllById(ids);
    }
}
