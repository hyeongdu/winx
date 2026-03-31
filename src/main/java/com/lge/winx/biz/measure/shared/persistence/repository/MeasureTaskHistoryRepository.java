package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasureTaskHistoryRepository extends JpaRepository<MeasureTaskHistory, Long> {
    Page<MeasureTaskHistory> findByMeasureTaskIdInOrderByVersionAsc(Collection<Long> measureTaskIds, Pageable pageable);

    /**
     * 실행 Task 이력 UI용 — 버전 스냅샷 중 실제로 추적 필드가 바뀐 행만 (is_changed = true).
     */
    Page<MeasureTaskHistory> findByMeasureTaskIdInAndIsChangedTrueOrderByVersionDescIdAsc(
            Collection<Long> measureTaskIds, Pageable pageable);

    @Query("SELECT MAX(h.version) FROM MeasureTaskHistory h WHERE h.measureTaskId = :measureTaskId")
    Optional<Integer> findMaxVersionByMeasureTaskId(@Param("measureTaskId") Long measureTaskId);

    @Query("SELECT MAX(h.version) FROM MeasureTaskHistory h WHERE h.measureTaskId IN "
            + "(SELECT t.id FROM MeasureTask t WHERE t.nodeMeasureId = :nodeMeasureId)")
    Optional<Integer> findMaxVersionByNodeMeasureId(@Param("nodeMeasureId") Long nodeMeasureId);
}
