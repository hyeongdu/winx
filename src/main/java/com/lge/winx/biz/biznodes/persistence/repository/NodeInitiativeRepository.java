package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.Collection;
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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update node_initiative i
            set i.pmo_id = CASE WHEN :updatePmo = true THEN :pmoId ELSE i.pmo_id END,
                i.module_leader_id = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE i.module_leader_id END,
                i.module_controller_id = CASE WHEN :updateController = true THEN :moduleControllerId ELSE i.module_controller_id END,
                i.board_coach_id = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE i.board_coach_id END,
                i.upd_id = :updId, i.upd_dtm = :updDtm
            where i.is_active = true and i.is_tmp = false and i.node_business_id = :businessId
              and (
                i.node_project_id in (
                  select p.id from node_project p
                  where p.is_active = true and p.is_tmp = false and p.node_business_id = :businessId
                    and p.node_workstream_id in (
                      select w.id from node_workstream w
                      where w.node_module_id = :moduleId and w.is_active = true and w.is_tmp = false
                        and w.node_business_id = :businessId))
                or (
                  i.node_project_id is null
                  and i.node_workstream_id in (
                    select w.id from node_workstream w
                    where w.node_module_id = :moduleId and w.is_active = true and w.is_tmp = false
                      and w.node_business_id = :businessId)))""",
            nativeQuery = true)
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
    @Query(value = """
            update node_initiative i
            set i.pmo_id = CASE WHEN :updatePmo = true THEN :pmoId ELSE i.pmo_id END,
                i.module_leader_id = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE i.module_leader_id END,
                i.module_controller_id = CASE WHEN :updateController = true THEN :moduleControllerId ELSE i.module_controller_id END,
                i.board_coach_id = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE i.board_coach_id END,
                i.upd_id = :updId, i.upd_dtm = :updDtm
            where i.is_active = true and i.is_tmp = false and i.node_business_id = :businessId
              and (
                i.node_project_id in (
                  select p.id from node_project p
                  where p.node_workstream_id = :workstreamId and p.is_active = true and p.is_tmp = false
                    and p.node_business_id = :businessId)
                or (i.node_project_id is null and i.node_workstream_id = :workstreamId))""",
            nativeQuery = true)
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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeInitiative i
            set i.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE i.pmoId END,
                i.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE i.moduleLeaderId END,
                i.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE i.moduleControllerId END,
                i.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE i.boardCoachId END,
                i.updId = :updId, i.updDtm = :updDtm
            where i.nodeProjectId = :projectId and i.isActive = true and i.isTmp = false
              and i.nodeBusinessId = :businessId""")
    int bulkUpdateSubtreeStaffingUnderProject(
            @Param("projectId") Long projectId,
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
            select i.id
            from NodeInitiative i
            where i.nodeWorkstreamId in :workstreamIds
              and i.nodeProjectId is null
              and i.nodeBusinessId = :businessId
              and i.isActive = true
              and i.isTmp = false
              and i.isAuthInheritanceDetached = false
            """)
    List<Long> findInheritedInitiativeIdsByWorkstreamIds(
            @Param("workstreamIds") Collection<Long> workstreamIds,
            @Param("businessId") Long businessId);

    @Query("""
            select i.id
            from NodeInitiative i
            where i.nodeProjectId in :projectIds
              and i.nodeBusinessId = :businessId
              and i.isActive = true
              and i.isTmp = false
              and i.isAuthInheritanceDetached = false
            """)
    List<Long> findInheritedInitiativeIdsByProjectIds(
            @Param("projectIds") Collection<Long> projectIds,
            @Param("businessId") Long businessId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeInitiative i
            set i.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE i.pmoId END,
                i.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE i.moduleLeaderId END,
                i.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE i.moduleControllerId END,
                i.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE i.boardCoachId END,
                i.updId = :updId, i.updDtm = :updDtm
            where i.id in :ids
              and (
                i.pmoId <> :pmoId
                or i.moduleLeaderId <> :moduleLeaderId
                or i.moduleControllerId <> :moduleControllerId
                or i.boardCoachId <> :boardCoachId
              )
            """)
    int bulkUpdateInitiativesByIds(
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
