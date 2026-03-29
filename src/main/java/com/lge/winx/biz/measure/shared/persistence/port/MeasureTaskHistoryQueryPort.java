package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeasureTaskHistoryQueryPort {
    Page<MeasureTaskHistory> findByMeasureTaskIds(Collection<Long> measureTaskIds, Pageable pageable);

    /** {@link MeasureTaskHistory#getIsChanged()} 가 true 인 행만 (같은 버전 내 미변경 task 행 제외). */
    Page<MeasureTaskHistory> findChangedByMeasureTaskIds(Collection<Long> measureTaskIds, Pageable pageable);

    Optional<Integer> findMaxVersionByMeasureTaskId(Long measureTaskId);

    Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId);

    List<MeasureTaskHistory> findByIdIn(List<Long> ids);
}
