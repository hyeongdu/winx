package com.lge.winx.old.feature.measure.process.repository;

import com.lge.winx.old.domain.measure.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    
    // 특정 Measure의 모든 Task 조회 (sort_index 기준 오름차순) - useYn = true만
    @Query("SELECT t FROM Task t WHERE t.measure.id = :measureId AND t.useYn = true ORDER BY t.sortIndex ASC")
    List<Task> findByMeasureIdAndUseYnTrueOrderBySortIndexAsc(@Param("measureId") Long measureId);
    
    // 특정 Measure의 Task 개수 조회 - useYn = true만
    @Query("SELECT COUNT(t) FROM Task t WHERE t.measure.id = :measureId AND t.useYn = true")
    long countByMeasureIdAndUseYnTrue(@Param("measureId") Long measureId);
    
    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용 (단일 삭제)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.useYn = false WHERE t.id = :id")
    void softDeleteById(@Param("id") Long id);
    
    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용 (여러 개 삭제)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.useYn = false WHERE t.id IN :ids")
    void softDeleteByIdIn(@Param("ids") List<Long> ids);
    
    // 기존 메서드들 (하위 호환성 유지 - deprecated)
    @Deprecated
    List<Task> findByMeasureIdOrderBySortIndexAsc(Long measureId);
    
    @Deprecated
    long countByMeasureId(Long measureId);
    
    @Deprecated
    void deleteAllByIdIn(List<Long> ids);
}

