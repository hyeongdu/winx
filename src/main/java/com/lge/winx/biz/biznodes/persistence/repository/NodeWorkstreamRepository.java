package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;

public interface NodeWorkstreamRepository extends JpaRepository<NodeWorkstream, Long> {
    java.util.Optional<NodeWorkstream> findByIdAndIsActiveTrue(Long id);

    List<NodeWorkstream> findByNodeModuleIdInAndIsActiveTrue(List<Long> nodeModuleIds);
    List<NodeWorkstream> findByNodeModuleIdAndIsActiveTrueAndIsTmpFalseOrderByNameAsc(Long nodeModuleId);

    @Query("select w.id from NodeWorkstream w where w.nodeModuleId in :nodeModuleIds and w.isActive = true")
    List<Long> findIdsByNodeModuleIdInAndIsActiveTrue(@Param("nodeModuleIds") List<Long> nodeModuleIds);

    boolean existsByNodeModuleIdAndNameAndIdNot(Long nodeModuleId, String name, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update NodeWorkstream w set w.isActive = false, w.updId = :updId, w.updDtm = :updDtm "
            + "where w.id in :ids and w.isActive = true")
    int deactivateByIds(@Param("ids") List<Long> ids,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeWorkstream w
            set w.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE w.pmoId END,
                w.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE w.moduleLeaderId END,
                w.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE w.moduleControllerId END,
                w.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE w.boardCoachId END,
                w.updId = :updId, w.updDtm = :updDtm
            where w.nodeModuleId = :moduleId and w.isActive = true and w.isTmp = false
              and w.nodeBusinessId = :businessId""")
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

    @Query("""
            select w.id
            from NodeWorkstream w
            where w.nodeModuleId = :moduleId
              and w.nodeBusinessId = :businessId
              and w.isActive = true
              and w.isTmp = false
              and w.isAuthInheritanceDetached = false
            """)
    List<Long> findInheritedWorkstreamIdsByModuleId(
            @Param("moduleId") Long moduleId,
            @Param("businessId") Long businessId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NodeWorkstream w
            set w.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE w.pmoId END,
                w.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE w.moduleLeaderId END,
                w.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE w.moduleControllerId END,
                w.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE w.boardCoachId END,
                w.updId = :updId, w.updDtm = :updDtm
            where w.id in :ids
              and (
                w.pmoId <> :pmoId
                or w.moduleLeaderId <> :moduleLeaderId
                or w.moduleControllerId <> :moduleControllerId
                or w.boardCoachId <> :boardCoachId
              )
            """)
    int bulkUpdateWorkstreamsByIds(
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
