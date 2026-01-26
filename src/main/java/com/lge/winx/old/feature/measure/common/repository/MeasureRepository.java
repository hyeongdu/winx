package com.lge.winx.old.feature.measure.common.repository;

import com.lge.winx.old.domain.measure.Measure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MeasureRepository extends JpaRepository<Measure, Long> {

    // Measure 상세 조회 시 연관된 엔티티들을 함께 로드
    @Query("SELECT DISTINCT m FROM Measure m " +
            "LEFT JOIN FETCH m.module module " +
            "LEFT JOIN FETCH module.moduleLeader modLeader " +
            "LEFT JOIN FETCH module.folder moduleFolder " +
            "LEFT JOIN FETCH m.workstream workstream " +
            "LEFT JOIN FETCH workstream.module workstreamModule " +
            "LEFT JOIN FETCH workstreamModule.folder workstreamModuleFolder " +
            "LEFT JOIN FETCH m.project project " +
            "LEFT JOIN FETCH project.workstream projectWorkstream " +
            "LEFT JOIN FETCH projectWorkstream.module projectModule " +
            "LEFT JOIN FETCH projectModule.folder projectModuleFolder " +
            "LEFT JOIN FETCH m.initiative initiative " +
            "LEFT JOIN FETCH initiative.project initiativeProject " +
            "LEFT JOIN FETCH initiativeProject.workstream initiativeWorkstream " +
            "LEFT JOIN FETCH initiativeWorkstream.module initiativeModule " +
            "LEFT JOIN FETCH initiativeModule.folder initiativeModuleFolder " +
            "LEFT JOIN FETCH initiative.workstream initiativeWorkstreamDirect " +
            "LEFT JOIN FETCH initiativeWorkstreamDirect.module initiativeModuleDirect " +
            "LEFT JOIN FETCH initiativeModuleDirect.folder initiativeModuleDirectFolder " +
            "LEFT JOIN FETCH m.creator " +
            "LEFT JOIN FETCH m.gateLevel " +
            "LEFT JOIN FETCH m.measureType " +
            "LEFT JOIN FETCH m.legalEntity " +
            "LEFT JOIN FETCH m.costCenter " +
            "LEFT JOIN FETCH m.ohAccount " +
            "WHERE m.id = :id AND m.useYn = true")
    Optional<Measure> findByIdWithModuleLeader(@Param("id") Long id);

    // 특정 모듈의 측정값 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT m FROM Measure m WHERE m.module.id = :moduleId AND m.useYn = true ORDER BY m.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Measure> findByModuleIdAndUseYnTrue(@Param("moduleId") Long moduleId);

    // 특정 워크스트림의 측정값 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT m FROM Measure m WHERE m.workstream.id = :workstreamId AND m.useYn = true ORDER BY m.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Measure> findByWorkstreamIdAndUseYnTrue(@Param("workstreamId") Long workstreamId);

    // 특정 프로젝트의 측정값 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT m FROM Measure m WHERE m.project.id = :projectId AND m.useYn = true ORDER BY m.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Measure> findByProjectIdAndUseYnTrue(@Param("projectId") Long projectId);

    // 특정 Initiative의 측정값 조회 (useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT m FROM Measure m WHERE m.initiative.id = :initiativeId AND m.useYn = true ORDER BY m.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Measure> findByInitiativeIdAndUseYnTrue(@Param("initiativeId") Long initiativeId);

    // [Optimized] Bulk fetch methods for Measure
    @Query("SELECT m FROM Measure m WHERE m.module.id IN :moduleIds AND m.useYn = true ORDER BY m.name ASC")
    List<Measure> findByModuleIdInAndUseYnTrue(@Param("moduleIds") List<Long> moduleIds);

    @Query("SELECT m FROM Measure m WHERE m.workstream.id IN :workstreamIds AND m.useYn = true ORDER BY m.name ASC")
    List<Measure> findByWorkstreamIdInAndUseYnTrue(@Param("workstreamIds") List<Long> workstreamIds);

    @Query("SELECT m FROM Measure m WHERE m.project.id IN :projectIds AND m.useYn = true ORDER BY m.name ASC")
    List<Measure> findByProjectIdInAndUseYnTrue(@Param("projectIds") List<Long> projectIds);

    @Query("SELECT m FROM Measure m WHERE m.initiative.id IN :initiativeIds AND m.useYn = true ORDER BY m.name ASC")
    List<Measure> findByInitiativeIdInAndUseYnTrue(@Param("initiativeIds") List<Long> initiativeIds);

    // 기존 메서드들 (하위 호환성 유지)
    List<Measure> findByModuleId(Long moduleId);

    List<Measure> findByWorkstreamId(Long workstreamId);

    List<Measure> findByProjectId(Long projectId);

    List<Measure> findByInitiativeId(Long initiativeId);

    // KPI 통계용 쿼리
    // folderId가 지정된 경우, 상위 계층을 따라 root folder까지 추적하여 필터링
    // root_folder_id를 사용하여 쿼리 단순화 (성능 최적화)
    @Query("SELECT COUNT(m) FROM Measure m WHERE m.useYn = true " +
            "AND m.gateLevel.statusCode = :gateLevel " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId)")
    long countByGateLevelStatusCode(@Param("gateLevel") Integer gateLevel, @Param("folderId") Long folderId);

    // folderId가 지정된 경우, root_folder_id가 NULL이거나 다른 folderId를 가진 Measure 개수 확인 (데이터
    // 무결성 검증용)
    @Query("SELECT COUNT(m) FROM Measure m WHERE m.useYn = true " +
            "AND m.gateLevel.statusCode = :gateLevel " +
            "AND :folderId IS NOT NULL " +
            "AND (m.rootFolder IS NULL OR m.rootFolder.id != :folderId)")
    long countByGateLevelStatusCodeWithNullFolder(@Param("gateLevel") Integer gateLevel,
            @Param("folderId") Long folderId);

    @Query("SELECT COUNT(m) FROM Measure m WHERE m.useYn = true " +
            "AND m.creator.id = :creatorId " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId)")
    long countByCreatorId(@Param("creatorId") String creatorId, @Param("folderId") Long folderId);

    // folderId가 지정된 경우, root_folder_id가 NULL이거나 다른 folderId를 가진 Measure 개수 확인 (데이터
    // 무결성 검증용)
    @Query("SELECT COUNT(m) FROM Measure m WHERE m.useYn = true " +
            "AND m.creator.id = :creatorId " +
            "AND :folderId IS NOT NULL " +
            "AND (m.rootFolder IS NULL OR m.rootFolder.id != :folderId)")
    long countByCreatorIdWithNullFolder(@Param("creatorId") String creatorId, @Param("folderId") Long folderId);

    @Query("SELECT COUNT(m) FROM Measure m WHERE m.useYn = true " +
            "AND m.creator.id = :creatorId " +
            "AND m.gateLevel.statusCode >= :gateLevel " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId)")
    long countByCreatorIdAndGateLevelStatusCodeGreaterThanEqual(
            @Param("creatorId") String creatorId,
            @Param("gateLevel") Integer gateLevel,
            @Param("folderId") Long folderId);

    @Query("SELECT COUNT(m) FROM Measure m WHERE m.useYn = true " +
            "AND m.creator.id = :creatorId " +
            "AND m.gateLevel.statusCode = :gateLevel " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId)")
    long countByCreatorIdAndGateLevelStatusCode(
            @Param("creatorId") String creatorId,
            @Param("gateLevel") Integer gateLevel,
            @Param("folderId") Long folderId);

    // 내가 승인요청한 Measure 목록 조회 (gate_level >= 1)
    List<Measure> findByCreatorIdAndGateLevelStatusCodeGreaterThanEqualOrderByModifiedDateDesc(String creatorId,
            Integer gateLevel);

    // 모든 승인요청한 Measure 목록 조회 (gate_level >= 1) - 권한이 있는 사용자용
    List<Measure> findByGateLevelStatusCodeGreaterThanEqualOrderByModifiedDateDesc(Integer gateLevel);

    // 승인자 기준으로 승인요청한 Measure 목록 조회 (controllerId 필드로)
    List<Measure> findByControllerIdAndGateLevelStatusCodeGreaterThanEqualOrderByModifiedDateDesc(String controllerId,
            Integer gateLevel);

    // PMO 승인자 기준으로 승인요청한 Measure 목록 조회 (pmoId 필드로, GATE1 승인 요청)
    List<Measure> findByPmoIdAndGateLevelStatusCodeGreaterThanEqualOrderByModifiedDateDesc(String pmoId,
            Integer gateLevel);

    // 전체 Measure 조회 시 상위 계층 정보를 함께 로드 (HierarchyService용)
    @Query("SELECT DISTINCT m FROM Measure m " +
            "LEFT JOIN FETCH m.module " +
            "LEFT JOIN FETCH m.workstream " +
            "LEFT JOIN FETCH m.project " +
            "LEFT JOIN FETCH m.initiative " +
            "LEFT JOIN FETCH m.gateLevel " +
            "WHERE m.useYn = true " +
            "ORDER BY m.registeredDate DESC")
    List<Measure> findAllWithHierarchy();

    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Measure m SET m.useYn = false WHERE m.id = :id")
    void softDeleteById(@Param("id") Long id);

    // [Performance Optimization] Owner 목록 조회 (중복 제거)
    @Query("SELECT DISTINCT m.measureOwner FROM Measure m " +
            "WHERE m.useYn = true " +
            "AND m.measureOwner IS NOT NULL " +
            "AND (:moduleId IS NULL OR m.module.id = :moduleId) " +
            "AND (:workstreamId IS NULL OR m.workstream.id = :workstreamId) " +
            "AND (:projectId IS NULL OR m.project.id = :projectId) " +
            "AND (:initiativeId IS NULL OR m.initiative.id = :initiativeId) " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId) " +
            "ORDER BY m.measureOwner ASC")
    List<String> findDistinctMeasureOwners(
            @Param("moduleId") Long moduleId,
            @Param("workstreamId") Long workstreamId,
            @Param("projectId") Long projectId,
            @Param("initiativeId") Long initiativeId,
            @Param("folderId") Long folderId);

    // [Performance Optimization] 필터링된 Measure 조회 (페이징 지원)
    //
    // 페이징: FE에서 선택한 페이지 사이즈(10, 20, 50) 단위로 조회하며, 페이지 이동 시 API를 호출하여 DB에서 읽어옴
    //
    // 권한별 조회 조건 (node_measures 테이블 기준):
    // 1. ADMIN: userId가 null이면 모든 Measure 조회 (node_measures 테이블의 모든 데이터)
    // 2. 일반 사용자 (Measure owner, Controller, Module leader, PMO, Board coach 권한):
    // userId가 null이 아니면 다음 컬럼 중 하나라도 일치하는 Measure 조회:
    // - creator_id = userId
    // - measure_owner = userId
    // - module_leader = userId
    // - board_coach = userId
    // - pmo = userId
    // - controller = userId
    @Query("SELECT DISTINCT m FROM Measure m " +
            "LEFT JOIN FETCH m.module " +
            "LEFT JOIN FETCH m.workstream " +
            "LEFT JOIN FETCH m.project " +
            "LEFT JOIN FETCH m.initiative " +
            "LEFT JOIN FETCH m.gateLevel " +
            "WHERE m.useYn = true " +
            "AND (" +
            "     (:moduleId IS NOT NULL AND m.module.id = :moduleId) OR " +
            "     (:moduleIds IS NOT NULL AND m.module.id IN :moduleIds) OR " +
            "     (:workstreamId IS NOT NULL AND m.workstream.id = :workstreamId) OR " +
            "     (:workstreamIds IS NOT NULL AND m.workstream.id IN :workstreamIds) OR " +
            "     (:projectIds IS NOT NULL AND m.project.id IN :projectIds) OR " +
            "     (:initiativeIds IS NOT NULL AND m.initiative.id IN :initiativeIds) OR " +
            "     (:moduleId IS NULL AND :moduleIds IS NULL AND :workstreamId IS NULL AND :workstreamIds IS NULL AND :projectIds IS NULL AND :initiativeIds IS NULL)"
            +
            ") " +
            "AND (:startDate IS NULL OR m.registeredDate >= :startDate) " +
            "AND (:endDate IS NULL OR m.registeredDate <= :endDate) " +
            "AND (:searchKeyword IS NULL OR (" +
            "     LOWER(m.name) LIKE LOWER(CONCAT('%', :searchKeyword, '%')) OR " +
            "     LOWER(m.measureId) LIKE LOWER(CONCAT('%', :searchKeyword, '%')) OR " +
            "     (m.description IS NOT NULL AND LOWER(m.description) LIKE LOWER(CONCAT('%', :searchKeyword, '%'))) OR "
            +
            "     (m.creator IS NOT NULL AND LOWER(m.creator.name) LIKE LOWER(CONCAT('%', :searchKeyword, '%'))) OR "
            +
            "     (m.measureOwner IS NOT NULL AND LOWER(m.measureOwner) LIKE LOWER(CONCAT('%', :searchKeyword, '%'))))) "
            +
            "AND (:measureOwner IS NULL OR m.measureOwner = :measureOwner) " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId) " +
            "AND (:folderPathPrefix IS NULL OR (m.hierarchyPath LIKE CONCAT(:folderPathPrefix, '/%') OR m.hierarchyPath = :folderPathPrefix)) "
            +
            "AND (:userId IS NULL OR " +
            "     m.creator.id = :userId OR " +
            "     m.measureOwner = :userId OR " +
            "     m.moduleLeaderId = :userId OR " +
            "     m.boardCoachId = :userId OR " +
            "     m.pmoId = :userId OR " +
            "     m.controllerId = :userId) " +
            "ORDER BY m.registeredDate DESC")
    Page<Measure> findAllWithFilters(
            @Param("moduleId") Long moduleId,
            @Param("moduleIds") List<Long> moduleIds,
            @Param("workstreamId") Long workstreamId,
            @Param("workstreamIds") List<Long> workstreamIds,
            @Param("projectIds") List<Long> projectIds,
            @Param("initiativeIds") List<Long> initiativeIds,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("searchKeyword") String searchKeyword,
            @Param("measureOwner") String measureOwner,
            @Param("folderId") Long folderId,
            @Param("folderPathPrefix") String folderPathPrefix,
            @Param("userId") String userId,
            Pageable pageable);

    // [New] 경로 기반 Measure 조회
    List<Measure> findByHierarchyPathStartingWith(String prefix);

    // [New] 경로 Prefix 일괄 업데이트 (폴더 이동 시)
    @Modifying
    @Query("UPDATE Measure m SET m.hierarchyPath = REPLACE(m.hierarchyPath, :oldPrefix, :newPrefix), m.folderDepth = m.folderDepth + :depthDelta WHERE m.hierarchyPath LIKE CONCAT(:oldPrefix, '%') AND m.useYn = true")
    void updateHierarchyPathPrefixAndDepth(@Param("oldPrefix") String oldPrefix,
            @Param("newPrefix") String newPrefix, @Param("depthDelta") Integer depthDelta);

    // [New] Root Folder ID 일괄 업데이트 (최상위 폴더 이동 시)
    @Modifying
    @Query("UPDATE Measure m SET m.rootFolder.id = :newRootId WHERE m.rootFolder.id = :oldRootId AND m.useYn = true")
    void updateRootFolderId(@Param("oldRootId") Long oldRootId, @Param("newRootId") Long newRootId);

    // [New] 경로 기반 Root Folder ID 일괄 업데이트 (서브트리 이동 시)
    @Modifying
    @Query("UPDATE Measure m SET m.rootFolder.id = :newRootId WHERE m.hierarchyPath LIKE CONCAT(:prefix, '%') AND m.useYn = true")
    void updateRootFolderIdByHierarchyPathPrefix(@Param("prefix") String prefix, @Param("newRootId") Long newRootId);
}
