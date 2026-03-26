package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeasureTaskHistoryQueryPort {
    Page<MeasureTaskHistory> findByMeasureTaskIds(Collection<Long> measureTaskIds, Pageable pageable);

    Optional<Integer> findMaxVersionByMeasureTaskId(Long measureTaskId);

    Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId);

    List<MeasureTaskHistory> findByIdIn(List<Long> ids);
}
