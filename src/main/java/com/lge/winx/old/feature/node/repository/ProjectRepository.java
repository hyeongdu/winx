package com.lge.winx.old.feature.node.repository;

import com.lge.winx.old.domain.hierarchy.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    // 특정 워크스트림의 프로젝트 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT p FROM Project p WHERE p.workstream.id = :workstreamId AND p.useYn = true ORDER BY p.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Project> findByWorkstreamIdAndUseYnTrue(@Param("workstreamId") Long workstreamId);

    // [Optimized] 여러 워크스트림의 프로젝트 일괄 조회
    @Query("SELECT p FROM Project p WHERE p.workstream.id IN :workstreamIds AND p.useYn = true ORDER BY p.name ASC")
    List<Project> findByWorkstreamIdInAndUseYnTrue(@Param("workstreamIds") List<Long> workstreamIds);

    // 전체 프로젝트 조회 시 부모 정보(Workstream)를 함께 로드 (NodeService용)
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.workstream WHERE p.useYn = true")
    List<Project> findAllWithWorkstream();

    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Project p SET p.useYn = false WHERE p.id = :id")
    void softDeleteById(@Param("id") Long id);

    // 기존 메서드들 (하위 호환성 유지)
    List<Project> findByWorkstreamId(Long workstreamId);
}
