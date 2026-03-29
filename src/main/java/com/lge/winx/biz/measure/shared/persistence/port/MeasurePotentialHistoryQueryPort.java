package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeasurePotentialHistoryQueryPort {
    Optional<Integer> findMaxVersionByMeasurePotentialId(Long measurePotentialId);

    /** 해당 node_measure에 속한 모든 potential 이력 중 최대 version (없으면 empty). */
    Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId);

    List<MeasurePotentialHistory> findAllByMeasurePotentialId(Long potentialId);

    List<MeasurePotentialHistory> findAllByNodeMeasureIdAndVersion(Long nodeMeasureId, Integer version);

    List<MeasurePotentialHistory> findAllHistoryByNodeMeasureId(Long nodeMeasureId);

    Page<MeasurePotentialHistory> findHistoryByMeasurePotentialIds(Collection<Long> measurePotentialIds, Pageable pageable);

    List<MeasurePotentialHistory> findByIdIn(List<Long> ids);

    List<MeasurePotentialDetailHistory> findDetailsByMeasurePotentialHistoryId(Long measurePotentialHistoryId);

    List<MeasurePotentialDetailHistory> findDetailsByHistoryIds(List<Long> historyIds);
}
