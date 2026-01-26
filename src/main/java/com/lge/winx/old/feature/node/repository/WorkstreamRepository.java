package com.lge.winx.old.feature.node.repository;

import com.lge.winx.old.domain.hierarchy.Workstream;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.util.List;

@Repository
public interface WorkstreamRepository extends JpaRepository<Workstream, Long> {

    // 특정 모듈의 워크스트림 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT w FROM Workstream w WHERE w.module.id = :moduleId AND w.useYn = true ORDER BY w.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Workstream> findByModuleIdAndUseYnTrue(@Param("moduleId") Long moduleId);

    // [Optimized] 여러 모듈의 워크스트림 일괄 조회
    @Query("SELECT w FROM Workstream w WHERE w.module.id IN :moduleIds AND w.useYn = true ORDER BY w.name ASC")
    List<Workstream> findByModuleIdInAndUseYnTrue(@Param("moduleIds") List<Long> moduleIds);

    // 전체 워크스트림 조회 시 부모 정보(Module)를 함께 로드 (NodeService용)
    @Query("SELECT DISTINCT w FROM Workstream w LEFT JOIN FETCH w.module WHERE w.useYn = true")
    List<Workstream> findAllWithModule();

    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Workstream w SET w.useYn = false WHERE w.id = :id")
    void softDeleteById(@Param("id") Long id);

    // 기존 메서드들 (하위 호환성 유지)
    List<Workstream> findByModuleId(Long moduleId);
}
