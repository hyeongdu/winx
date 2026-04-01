package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.repository.projection.NodeMeasureStaffingProjection;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NodeMeasureRepository extends JpaRepository<NodeMeasure, Long> {
        List<NodeMeasure> findByMeasureOwnerId(Long measureOwnerId);

        List<NodeMeasure> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);

        List<NodeMeasure> findByMeasureOwnerIdAndNodeBusinessId(Long measureOwnerId, Long nodeBusinessId);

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
        @Query("update NodeMeasure n set n.pmoId = :pmoId, " +
                        "n.moduleLeaderId = :moduleLeaderId, " +
                        "n.moduleControllerId = :moduleControllerId, " +
                        "n.boardCoachId = :boardCoachId, " +
                        "n.updId = :updId, " +
                        "n.updDtm = :updDtm " +
                        "where n.id = :id")
        int updateStaffing(@Param("id") Long id,
                        @Param("pmoId") Long pmoId,
                        @Param("moduleLeaderId") Long moduleLeaderId,
                        @Param("moduleControllerId") Long moduleControllerId,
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

}
