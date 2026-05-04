package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.repository.projection.NodeMeasureStaffingProjection;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NodeMeasureRepository extends JpaRepository<NodeMeasure, Long> {
        List<NodeMeasure> findByMeasureOwnerId(Long measureOwnerId);

        List<NodeMeasure> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);

        List<NodeMeasure> findByMeasureOwnerIdAndNodeBusinessId(Long measureOwnerId, Long nodeBusinessId);

        @Query(value = "select n from NodeMeasure n " +
                        "where n.measureOwnerId = :measureOwnerId " +
                        "and n.nodeBusinessId = :businessId " +
                        "and n.measureStatusCode = :measureStatusCode " +
                        "and n.measureLevelCode in :measureLevelCodes " +
                        "and n.isActive = true " +
                        "and (:search is null or :search = '' or lower(n.name) like lower(concat('%', :search, '%')) or lower(n.trackingId) like lower(concat('%', :search, '%')))",
               countQuery = "select count(n) from NodeMeasure n " +
                        "where n.measureOwnerId = :measureOwnerId " +
                        "and n.nodeBusinessId = :businessId " +
                        "and n.measureStatusCode = :measureStatusCode " +
                        "and n.measureLevelCode in :measureLevelCodes " +
                        "and n.isActive = true " +
                        "and (:search is null or :search = '' or lower(n.name) like lower(concat('%', :search, '%')) or lower(n.trackingId) like lower(concat('%', :search, '%')))")
        Page<NodeMeasure> findPageByMeasureOwnerIdAndNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        @Param("measureOwnerId") Long measureOwnerId,
                        @Param("businessId") Long nodeBusinessId,
                        @Param("measureStatusCode") String measureStatusCode,
                        @Param("measureLevelCodes") Collection<String> measureLevelCodes,
                        @Param("search") String search,
                        Pageable pageable);

        @Query("select n from NodeMeasure n " +
                        "where n.measureOwnerId = :measureOwnerId " +
                        "and n.nodeBusinessId = :businessId " +
                        "and n.measureStatusCode = :measureStatusCode " +
                        "and n.measureLevelCode in :measureLevelCodes " +
                        "and n.isActive = true " +
                        "and (:search is null or :search = '' or lower(n.name) like lower(concat('%', :search, '%')) or lower(n.trackingId) like lower(concat('%', :search, '%'))) "
                        +
                        "order by n.id")
        List<NodeMeasure> findByMeasureOwnerIdAndNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        @Param("measureOwnerId") Long measureOwnerId,
                        @Param("businessId") Long nodeBusinessId,
                        @Param("measureStatusCode") String measureStatusCode,
                        @Param("measureLevelCodes") Collection<String> measureLevelCodes,
                        @Param("search") String search);

        @Query(value = "select n from NodeMeasure n " +
                        "where n.nodeBusinessId = :businessId " +
                        "and n.measureStatusCode = :measureStatusCode " +
                        "and n.measureLevelCode in :measureLevelCodes " +
                        "and n.isActive = true " +
                        "and (:search is null or :search = '' or lower(n.name) like lower(concat('%', :search, '%')) or lower(n.trackingId) like lower(concat('%', :search, '%')))",
               countQuery = "select count(n) from NodeMeasure n " +
                        "where n.nodeBusinessId = :businessId " +
                        "and n.measureStatusCode = :measureStatusCode " +
                        "and n.measureLevelCode in :measureLevelCodes " +
                        "and n.isActive = true " +
                        "and (:search is null or :search = '' or lower(n.name) like lower(concat('%', :search, '%')) or lower(n.trackingId) like lower(concat('%', :search, '%')))")
        Page<NodeMeasure> findPageByNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        @Param("businessId") Long nodeBusinessId,
                        @Param("measureStatusCode") String measureStatusCode,
                        @Param("measureLevelCodes") Collection<String> measureLevelCodes,
                        @Param("search") String search,
                        Pageable pageable);

        @Query("select n from NodeMeasure n " +
                        "where n.nodeBusinessId = :businessId " +
                        "and n.measureStatusCode = :measureStatusCode " +
                        "and n.measureLevelCode in :measureLevelCodes " +
                        "and n.isActive = true " +
                        "and (:search is null or :search = '' or lower(n.name) like lower(concat('%', :search, '%')) or lower(n.trackingId) like lower(concat('%', :search, '%'))) "
                        +
                        "order by n.id")
        List<NodeMeasure> findByNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        @Param("businessId") Long nodeBusinessId,
                        @Param("measureStatusCode") String measureStatusCode,
                        @Param("measureLevelCodes") Collection<String> measureLevelCodes,
                        @Param("search") String search);

        @Query("SELECT n FROM NodeMeasure n WHERE n.nodeBusinessId = :businessId " +
                        "AND n.measureLevelCode IN :measureLevelCodes AND n.measureStatusCode = :measureStatusCode AND n.isActive = true")
        List<NodeMeasure> findByNodeBusinessIdAndMeasureLevelCodeInAndMeasureStatusCodeAndIsActiveTrue(
                        @Param("businessId") Long nodeBusinessId,
                        @Param("measureLevelCodes") List<String> measureLevelCodes,
                        @Param("measureStatusCode") String measureStatusCode);

        boolean existsByTrackingId(String trackingId);

        Optional<NodeMeasure> findByTrackingId(String trackingId);

        /** 동일 사업 내 여러 tracking_id 일괄 조회 (Mass Upload 검증용) */
        List<NodeMeasure> findByTrackingIdInAndNodeBusinessId(Collection<String> trackingIds, Long nodeBusinessId);

        @Query("select n from NodeMeasure n " +
                        "where n.nodeBusinessId = :businessId " +
                        "and n.isActive = true " +
                        "and (n.startYear is null or n.startYear <= :year) " +
                        "and (n.endYear is null or n.endYear >= :year) " +
                        "order by n.id")
        List<NodeMeasure> findByNodeBusinessIdAndYearForTree(@Param("businessId") Long businessId,
                        @Param("year") Integer year);

        boolean existsByNodeInitiativeIdInAndIsActiveTrue(List<Long> nodeInitiativeIds);

        boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name);

        boolean existsByNodeInitiativeIdAndNameAndIdNot(Long initiativeId, String name, Long id);

        @Query("select new com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto(" +
                        "min(n.startYear), max(n.endYear)) " +
                        "from NodeMeasure n " +
                        "where n.nodeBusinessId = :businessId " +
                        "and n.isActive = true " +
                        "and n.startYear is not null " +
                        "and n.endYear is not null")
        NodeMeasureYearRangeDto findYearRangeByBusinessId(@Param("businessId") Long businessId);

        @Modifying
        @Query("update NodeMeasure n set n.name = :name, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
        int updateName(@Param("id") Long id,
                        @Param("name") String name,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying
        @Query("update NodeMeasure n set n.measureOwnerId = :measureOwnerId, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
        int updateMeasureOwnerId(@Param("id") Long id,
                        @Param("measureOwnerId") Long measureOwnerId,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying
        @Query("update NodeMeasure n set n.isAuthInheritanceDetached = :isAuthInheritanceDetached, " +
                        "n.pmoId = :pmoId, " +
                        "n.moduleLeaderId = :moduleLeaderId, " +
                        "n.moduleControllerId = :moduleControllerId, " +
                        "n.boardCoachId = :boardCoachId, " +
                        "n.updId = :updId, " +
                        "n.updDtm = :updDtm " +
                        "where n.id = :id")
        int updateStaffing(@Param("id") Long id,
                        @Param("isAuthInheritanceDetached") Boolean isAuthInheritanceDetached,
                        @Param("pmoId") Long pmoId,
                        @Param("moduleLeaderId") Long moduleLeaderId,
                        @Param("moduleControllerId") Long moduleControllerId,
                        @Param("boardCoachId") Long boardCoachId,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query(
                nativeQuery = true,
                value =
                        """
                                update node_measure n
                                set n.pmo_id = CASE WHEN :updatePmo = true THEN :pmoId ELSE n.pmo_id END,
                                    n.module_leader_id = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE n.module_leader_id END,
                                    n.module_controller_id = CASE WHEN :updateController = true THEN :moduleControllerId ELSE n.module_controller_id END,
                                    n.board_coach_id = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE n.board_coach_id END,
                                    n.upd_id = :updId,
                                    n.upd_dtm = :updDtm
                                where n.is_active = 1
                                  and n.node_business_id = :businessId
                                  and n.node_initiative_id in (
                                    select i.id
                                    from node_initiative i
                                    where i.is_active = 1
                                      and i.is_tmp = 0
                                      and i.node_business_id = :businessId
                                      and (
                                        i.node_project_id in (
                                          select p.id
                                          from node_project p
                                          where p.is_active = 1
                                            and p.is_tmp = 0
                                            and p.node_business_id = :businessId
                                            and p.node_workstream_id in (
                                              select w.id
                                              from node_workstream w
                                              where w.node_module_id = :moduleId
                                                and w.is_active = 1
                                                and w.is_tmp = 0
                                                and w.node_business_id = :businessId))
                                        or (
                                          i.node_project_id is null
                                          and i.node_workstream_id in (
                                            select w.id
                                            from node_workstream w
                                            where w.node_module_id = :moduleId
                                              and w.is_active = 1
                                              and w.is_tmp = 0
                                              and w.node_business_id = :businessId))
                                      ))""")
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
        @Query(
                nativeQuery = true,
                value =
                        """
                                update node_measure n
                                set n.pmo_id = CASE WHEN :updatePmo = true THEN :pmoId ELSE n.pmo_id END,
                                    n.module_leader_id = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE n.module_leader_id END,
                                    n.module_controller_id = CASE WHEN :updateController = true THEN :moduleControllerId ELSE n.module_controller_id END,
                                    n.board_coach_id = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE n.board_coach_id END,
                                    n.upd_id = :updId,
                                    n.upd_dtm = :updDtm
                                where n.is_active = 1
                                  and n.node_business_id = :businessId
                                  and n.node_initiative_id in (
                                    select i.id
                                    from node_initiative i
                                    where i.is_active = 1
                                      and i.is_tmp = 0
                                      and i.node_business_id = :businessId
                                      and (
                                        i.node_project_id in (
                                          select p.id
                                          from node_project p
                                          where p.node_workstream_id = :workstreamId
                                            and p.is_active = 1
                                            and p.is_tmp = 0
                                            and p.node_business_id = :businessId)
                                        or (
                                          i.node_project_id is null
                                          and i.node_workstream_id = :workstreamId)))""")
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
        @Query(
                nativeQuery = true,
                value =
                        """
                                update node_measure n
                                set n.pmo_id = CASE WHEN :updatePmo = true THEN :pmoId ELSE n.pmo_id END,
                                    n.module_leader_id = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE n.module_leader_id END,
                                    n.module_controller_id = CASE WHEN :updateController = true THEN :moduleControllerId ELSE n.module_controller_id END,
                                    n.board_coach_id = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE n.board_coach_id END,
                                    n.upd_id = :updId,
                                    n.upd_dtm = :updDtm
                                where n.is_active = 1
                                  and n.node_business_id = :businessId
                                  and n.node_initiative_id in (
                                    select i.id
                                    from node_initiative i
                                    where i.node_project_id = :projectId
                                      and i.is_active = 1
                                      and i.is_tmp = 0
                                      and i.node_business_id = :businessId)""")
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

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query(
                nativeQuery = true,
                value =
                        """
                                update node_measure n
                                set n.pmo_id = CASE WHEN :updatePmo = true THEN :pmoId ELSE n.pmo_id END,
                                    n.module_leader_id = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE n.module_leader_id END,
                                    n.module_controller_id = CASE WHEN :updateController = true THEN :moduleControllerId ELSE n.module_controller_id END,
                                    n.board_coach_id = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE n.board_coach_id END,
                                    n.upd_id = :updId,
                                    n.upd_dtm = :updDtm
                                where n.node_initiative_id = :initiativeId
                                  and n.is_active = 1
                                  and n.node_business_id = :businessId""")
        int bulkUpdateSubtreeStaffingUnderInitiative(
                        @Param("initiativeId") Long initiativeId,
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

        @Modifying
        @Query("update NodeMeasure n set n.nodeInitiativeId = :nodeInitiativeId, n.name = :name, " +
                        "n.measureLegalEntityCode = :measureLegalEntityCode, n.measureCostCenterCode = :measureCostCenterCode, "
                        +
                        "n.departmentCode = :departmentCode, "
                        +
                        "n.measureOwnerId = :measureOwnerId, n.pmoId = :pmoId, n.moduleLeaderId = :moduleLeaderId, " +
                        "n.moduleControllerId = :moduleControllerId, n.boardCoachId = :boardCoachId, " +
                        "n.startYear = :startYear, n.endYear = :endYear, n.measureTypeCode = :measureTypeCode, " +
                        "n.currencyCode = :currencyCode, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
        int updateTemporary(@Param("id") Long id,
                        @Param("nodeInitiativeId") Long nodeInitiativeId,
                        @Param("name") String name,
                        @Param("measureLegalEntityCode") String measureLegalEntityCode,
                        @Param("measureCostCenterCode") String measureCostCenterCode,
                        @Param("departmentCode") String departmentCode,
                        @Param("measureOwnerId") Long measureOwnerId,
                        @Param("pmoId") Long pmoId,
                        @Param("moduleLeaderId") Long moduleLeaderId,
                        @Param("moduleControllerId") Long moduleControllerId,
                        @Param("boardCoachId") Long boardCoachId,
                        @Param("startYear") Integer startYear,
                        @Param("endYear") Integer endYear,
                        @Param("measureTypeCode") String measureTypeCode,
                        @Param("currencyCode") String currencyCode,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying
        @Query("update NodeMeasure n set n.measureCustomizedCode = :measureCustomizedCode, n.measureFrequencyCode = :measureFrequencyCode, n.measureAccountCode = :measureAccountCode, "
                        +
                        "n.description = :description, n.assumptionOfMeasure = :assumptionOfMeasure, n.currencyCode = :currencyCode, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
        int updateTemporaryIL1(@Param("id") Long id,
                        @Param("measureCustomizedCode") String measureCustomizedCode,
                        @Param("measureFrequencyCode") String measureFrequencyCode,
                        @Param("measureAccountCode") String measureAccountCode,
                        @Param("description") String description,
                        @Param("assumptionOfMeasure") String assumptionOfMeasure,
                        @Param("currencyCode") String currencyCode,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying
        @Query("update NodeMeasure n set n.measureCustomizedCode = :measureCustomizedCode, " +
                        "n.measureFrequencyCode = :measureFrequencyCode, " +
                        "n.description = :description, " +
                        "n.assumptionOfMeasure = :assumptionOfMeasure, " +
                        "n.updId = :updId, " +
                        "n.updDtm = :updDtm " +
                        "where n.id = :id and n.nodeBusinessId = :businessId")
        int updateForIL2(@Param("businessId") Long businessId,
                        @Param("id") Long id,
                        @Param("measureCustomizedCode") String measureCustomizedCode,
                        @Param("measureFrequencyCode") String measureFrequencyCode,
                        @Param("description") String description,
                        @Param("assumptionOfMeasure") String assumptionOfMeasure,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying
        @Query("update NodeMeasure n set n.isActive = :isActive, n.updId = :updId, n.updDtm = :updDtm " +
                        "where n.id = :id and n.nodeBusinessId = :businessId")
        int updateIsActive(@Param("businessId") Long businessId,
                        @Param("id") Long id,
                        @Param("isActive") boolean isActive,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("update NodeMeasure n set n.isSecure = :isSecure, n.updId = :updId, n.updDtm = :updDtm "
                        + "where n.id = :id and n.nodeBusinessId = :businessId")
        int updateIsSecure(@Param("businessId") Long businessId,
                        @Param("id") Long id,
                        @Param("isSecure") boolean isSecure,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Query("select n from NodeMeasure n where n.nodeBusinessId = :businessId " +
                        "and (:year is null or (n.startYear <= :year and (n.endYear is null or n.endYear >= :year))) " +
                        "and (:isActive is null or n.isActive = :isActive) " +
                        "and (:keyword is null or :keyword = '' or lower(n.name) like lower(concat('%', :keyword, '%')) or lower(n.trackingId) like lower(concat('%', :keyword, '%'))) "
                        +
                        "order by n.id")
        List<NodeMeasure> findByNodeBusinessIdAndYearAndIsActive(
                        @Param("businessId") Long businessId,
                        @Param("year") Integer year,
                        @Param("isActive") Boolean isActive,
                        @Param("keyword") String keyword);

        @Modifying
        @Query("update NodeMeasure n set n.realizationComment = :realizationComment, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
        int updateRealizationComment(@Param("id") Long id,
                        @Param("realizationComment") String realizationComment,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);

        @Query("select n from NodeMeasure n where n.isActive = true " +
                        "order by n.trackingId desc")
        List<NodeMeasure> findOptions();

        @Query("""
                        select n.id as id,
                                n.nodeBusinessId as nodeBusinessId,
                                n.pmoId as pmoId,
                                n.moduleLeaderId as moduleLeaderId,
                                n.moduleControllerId as moduleControllerId,
                                n.boardCoachId as boardCoachId,
                                n.measureOwnerId as measureOwnerId
                        from NodeMeasure n
                        where n.id = :measureId
                        """)
        Optional<NodeMeasureStaffingProjection> findStaffingByMeasureId(@Param("measureId") Long measureId);

        @Query("""
                        select n.id
                        from NodeMeasure n
                        where n.nodeInitiativeId in :initiativeIds
                          and n.nodeBusinessId = :businessId
                          and n.isActive = true
                          and n.isAuthInheritanceDetached = false
                        """)
        List<Long> findInheritedMeasureIdsByInitiativeIds(
                        @Param("initiativeIds") Collection<Long> initiativeIds,
                        @Param("businessId") Long businessId);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("""
                        update NodeMeasure n
                        set n.pmoId = CASE WHEN :updatePmo = true THEN :pmoId ELSE n.pmoId END,
                            n.moduleLeaderId = CASE WHEN :updateLeader = true THEN :moduleLeaderId ELSE n.moduleLeaderId END,
                            n.moduleControllerId = CASE WHEN :updateController = true THEN :moduleControllerId ELSE n.moduleControllerId END,
                            n.boardCoachId = CASE WHEN :updateCoach = true THEN :boardCoachId ELSE n.boardCoachId END,
                            n.updId = :updId,
                            n.updDtm = :updDtm
                        where n.id in :ids
                          and (
                            n.pmoId <> :pmoId
                            or n.moduleLeaderId <> :moduleLeaderId
                            or n.moduleControllerId <> :moduleControllerId
                            or n.boardCoachId <> :boardCoachId
                          )
                        """)
        int bulkUpdateMeasuresByIds(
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
