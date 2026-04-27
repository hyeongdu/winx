package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.Collection;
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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeProject p
            set p.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE p.pmoId END,
                p.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE p.moduleLeaderId END,
                p.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE p.moduleControllerId END,
                p.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE p.boardCoachId END,
                p.updId = :updId, p.updDtm = :updDtm
            where p.isActive = true and p.isTmp = false and p.nodeBusinessId = :businessId
              and p.nodeWorkstreamId in (
                select w.id from NodeWorkstream w
                where w.nodeModuleId = :moduleId and w.isActive = true and w.isTmp = false
                  and w.nodeBusinessId = :businessId)""")
    int bulkUpdateSubtreeStaffingUnderModule(
            @Param("moduleId") Long moduleId,
            @Param("businessId") Long businessId,
            @Param("updatePmo") boolean updatePmo,
            @Param("pmoId") Long pmoId,
            @Param("updateLeader") boolean updateLeader,
            @Param("moduleLeaderId") Long moduleLeaderId,
            @Param("updateController") boolean updateController,
            @Param("moduleControllerId") Long moduleControllerId,
            @Param("updateCoach") boolean updateCoach,
            @Param("boardCoachId") Long boardCoachId,
            @Param("updId") String updId,
            @Param("updDtm") LocalDateTime updDtm);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeProject p
            set p.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE p.pmoId END,
                p.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE p.moduleLeaderId END,
                p.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE p.moduleControllerId END,
                p.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE p.boardCoachId END,
                p.updId = :updId, p.updDtm = :updDtm
            where p.nodeWorkstreamId = :workstreamId and p.isActive = true and p.isTmp = false
              and p.nodeBusinessId = :businessId""")
    int bulkUpdateSubtreeStaffingUnderWorkstream(
            @Param("workstreamId") Long workstreamId,
            @Param("businessId") Long businessId,
            @Param("updatePmo") boolean updatePmo,
            @Param("pmoId") Long pmoId,
            @Param("updateLeader") boolean updateLeader,
            @Param("moduleLeaderId") Long moduleLeaderId,
            @Param("updateController") boolean updateController,
            @Param("moduleControllerId") Long moduleControllerId,
            @Param("updateCoach") boolean updateCoach,
            @Param("boardCoachId") Long boardCoachId,
            @Param("updId") String updId,
            @Param("updDtm") LocalDateTime updDtm);

    @Query("""
            select p.id
            from NodeProject p
            where p.nodeWorkstreamId in :workstreamIds
              and p.nodeBusinessId = :businessId
              and p.isActive = true
              and p.isTmp = false
              and p.isAuthInheritanceDetached = false
            """)
    List<Long> findInheritedProjectIdsByWorkstreamIds(
            @Param("workstreamIds") Collection<Long> workstreamIds,
            @Param("businessId") Long businessId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeProject p
            set p.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE p.pmoId END,
                p.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE p.moduleLeaderId END,
                p.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE p.moduleControllerId END,
                p.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE p.boardCoachId END,
                p.updId = :updId, p.updDtm = :updDtm
            where p.id in :ids
              and (
                p.pmoId <> :pmoId
                or p.moduleLeaderId <> :moduleLeaderId
                or p.moduleControllerId <> :moduleControllerId
                or p.boardCoachId <> :boardCoachId
              )
            """)
    int bulkUpdateProjectsByIds(
            @Param("ids") Collection<Long> ids,
            @Param("updatePmo") boolean updatePmo,
            @Param("pmoId") Long pmoId,
            @Param("updateLeader") boolean updateLeader,
            @Param("moduleLeaderId") Long moduleLeaderId,
            @Param("updateController") boolean updateController,
            @Param("moduleControllerId") Long moduleControllerId,
            @Param("updateCoach") boolean updateCoach,
            @Param("boardCoachId") Long boardCoachId,
            @Param("updId") String updId,
            @Param("updDtm") LocalDateTime updDtm);
}
