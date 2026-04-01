package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;

public interface NodeProjectRepository extends JpaRepository<NodeProject, Long> {
    java.util.Optional<NodeProject> findByIdAndIsActiveTrue(Long id);

    List<NodeProject> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);
    List<NodeProject> findByNodeWorkstreamIdAndIsActiveTrue(Long nodeWorkstreamId);
    List<NodeProject> findByNodeWorkstreamIdAndIsActiveTrueAndIsTmpFalseOrderByNameAsc(Long nodeWorkstreamId);

    @Query("select p.id from NodeProject p where p.nodeWorkstreamId in :nodeWorkstreamIds and p.isActive = true")
    List<Long> findIdsByNodeWorkstreamIdInAndIsActiveTrue(@Param("nodeWorkstreamIds") List<Long> nodeWorkstreamIds);

    boolean existsByNodeWorkstreamIdAndNameAndIdNot(Long nodeWorkstreamId, String name, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update NodeProject p set p.isActive = false, p.updId = :updId, p.updDtm = :updDtm "
            + "where p.id in :ids and p.isActive = true")
    int deactivateByIds(@Param("ids") List<Long> ids,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);
}
