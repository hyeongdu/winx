package com.lge.winx.old.feature.node.repository;

import com.lge.winx.old.domain.hierarchy.Initiative;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.util.List;

@Repository
public interface InitiativeRepository extends JpaRepository<Initiative, Long> {

    // 특정 워크스트림의 Initiative 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT i FROM Initiative i WHERE i.workstream.id = :workstreamId AND i.useYn = true ORDER BY i.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Initiative> findByWorkstreamIdAndUseYnTrue(@Param("workstreamId") Long workstreamId);

    // 특정 프로젝트의 Initiative 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT i FROM Initiative i WHERE i.project.id = :projectId AND i.useYn = true ORDER BY i.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Initiative> findByProjectIdAndUseYnTrue(@Param("projectId") Long projectId);

    // [Optimized] Bulk fetch methods
    @Query("SELECT i FROM Initiative i WHERE i.workstream.id IN :workstreamIds AND i.useYn = true ORDER BY i.name ASC")
    List<Initiative> findByWorkstreamIdInAndUseYnTrue(@Param("workstreamIds") List<Long> workstreamIds);

    @Query("SELECT i FROM Initiative i WHERE i.project.id IN :projectIds AND i.useYn = true ORDER BY i.name ASC")
    List<Initiative> findByProjectIdInAndUseYnTrue(@Param("projectIds") List<Long> projectIds);

    // 전체 Initiative 조회 시 부모 정보(Workstream, Project)를 함께 로드
    // (NodeService용)
    @Query("SELECT DISTINCT i FROM Initiative i LEFT JOIN FETCH i.workstream LEFT JOIN FETCH i.project WHERE i.useYn = true")
    List<Initiative> findAllWithParents();

    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Initiative i SET i.useYn = false WHERE i.id = :id")
    void softDeleteById(@Param("id") Long id);

    // 기존 메서드들 (하위 호환성 유지)
    List<Initiative> findByWorkstreamId(Long workstreamId);

    List<Initiative> findByProjectId(Long projectId);
}
