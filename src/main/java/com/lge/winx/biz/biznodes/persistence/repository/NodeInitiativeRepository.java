package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;

public interface NodeInitiativeRepository extends JpaRepository<NodeInitiative, Long> {
    java.util.Optional<NodeInitiative> findByIdAndIsActiveTrue(Long id);

    List<NodeInitiative> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);
    List<NodeInitiative> findByNodeWorkstreamIdAndIsActiveTrue(Long nodeWorkstreamId);
    List<NodeInitiative> findByNodeWorkstreamIdAndIsActiveTrueAndIsTmpFalseOrderByNameAsc(Long nodeWorkstreamId);

    List<NodeInitiative> findByNodeProjectIdInAndIsActiveTrue(List<Long> nodeProjectIds);
    List<NodeInitiative> findByNodeProjectIdAndIsActiveTrueAndIsTmpFalseOrderByNameAsc(Long nodeProjectId);

    @Query("select i.id from NodeInitiative i where i.nodeWorkstreamId in :nodeWorkstreamIds and i.isActive = true")
    List<Long> findIdsByNodeWorkstreamIdInAndIsActiveTrue(@Param("nodeWorkstreamIds") List<Long> nodeWorkstreamIds);

    @Query("select i.id from NodeInitiative i where i.nodeProjectId in :nodeProjectIds and i.isActive = true")
    List<Long> findIdsByNodeProjectIdInAndIsActiveTrue(@Param("nodeProjectIds") List<Long> nodeProjectIds);

    List<NodeInitiative> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);

    boolean existsByNodeWorkstreamIdAndNameAndIdNot(Long nodeWorkstreamId, String name, Long id);

    boolean existsByNodeProjectIdAndNameAndIdNot(Long nodeProjectId, String name, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update NodeInitiative i set i.isActive = false, i.updId = :updId, i.updDtm = :updDtm "
            + "where i.id in :ids and i.isActive = true")
    int deactivateByIds(@Param("ids") List<Long> ids,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);
}
