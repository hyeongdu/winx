package com.lge.winx.old.feature.measure.process.repository;

import com.lge.winx.old.domain.measure.GateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GateRequestRepository extends JpaRepository<GateRequest, Long> {

    // 특정 Measure의 모든 승인 요청 조회 (등록일 기준 내림차순)
    List<GateRequest> findByMeasureIdOrderByRegisteredDateDesc(Long measureId);

    // 특정 Measure의 모든 승인 요청 조회 (등록일 기준 내림차순, gateApprovers 포함)
    @Query("SELECT DISTINCT gr FROM GateRequest gr " +
            "JOIN FETCH gr.measure m " +
            "JOIN FETCH gr.requestStatus " +
            "LEFT JOIN FETCH gr.requester " +
            "LEFT JOIN FETCH gr.gateApprovers ga " +
            "LEFT JOIN FETCH ga.approver " +
            "LEFT JOIN FETCH ga.approvalStatus " +
            "LEFT JOIN FETCH ga.approverType " +
            "WHERE gr.measure.id = :measureId " +
            "ORDER BY gr.registeredDate DESC, ga.approvalOrder ASC")
    List<GateRequest> findByMeasureIdWithApproversOrderByRegisteredDateDesc(@Param("measureId") Long measureId);

    // 특정 Measure의 특정 from/to Gate 코드의 최신 승인 요청 조회
    Optional<GateRequest> findTopByMeasureIdAndFromGateCodeAndToGateCodeOrderByRegisteredDateDesc(
            Long measureId, Integer fromGateCode, Integer toGateCode);

    // 특정 요청자의 승인 요청 목록 조회
    @Query("SELECT gr FROM GateRequest gr JOIN FETCH gr.measure JOIN FETCH gr.requestStatus JOIN FETCH gr.requester "
            +
            "WHERE gr.requester.id = :requesterId ORDER BY gr.registeredDate DESC")
    List<GateRequest> findByRequesterIdOrderByRegisteredDateDesc(@Param("requesterId") String requesterId);

    // 특정 Measure의 특정 from/to Gate 코드 및 차수의 승인 요청 조회
    Optional<GateRequest> findByMeasureIdAndFromGateCodeAndToGateCodeAndRequestRound(
            Long measureId, Integer fromGateCode, Integer toGateCode, Integer requestRound);

    // 특정 Measure의 특정 from/to Gate 코드의 모든 승인 요청 조회
    List<GateRequest> findByMeasureIdAndFromGateCodeAndToGateCode(
            Long measureId, Integer fromGateCode, Integer toGateCode);

    // 특정 Measure의 특정 상태 코드의 승인 요청 조회
    @Query("SELECT gr FROM GateRequest gr WHERE gr.measure.id = :measureId AND gr.requestStatus.statusCode = :statusCode ORDER BY gr.registeredDate DESC")
    List<GateRequest> findByMeasureIdAndRequestStatusStatusCodeOrderByRegisteredDateDesc(
            @Param("measureId") Long measureId, @Param("statusCode") Integer statusCode);

    // 모든 승인 요청 조회 (요청자/승인자 구분 없이)
    @Query("SELECT DISTINCT gr FROM GateRequest gr JOIN FETCH gr.measure m JOIN FETCH gr.requestStatus " +
            "ORDER BY gr.registeredDate DESC")
    List<GateRequest> findAllWithMeasureOrderByRegisteredDateDesc();

    // [Optimized] 모든 승인 요청 및 관련 데이터 한 번에 조회 (N+1 방지)
    @Query("SELECT DISTINCT gr FROM GateRequest gr " +
            "JOIN FETCH gr.measure m " +
            "LEFT JOIN FETCH m.creator " +
            "JOIN FETCH gr.requestStatus " +
            "LEFT JOIN FETCH gr.requester " +
            "LEFT JOIN FETCH gr.gateApprovers ga " +
            "LEFT JOIN FETCH ga.approver " +
            "LEFT JOIN FETCH ga.approvalStatus " +
            "LEFT JOIN FETCH ga.approverType " +
            "ORDER BY gr.registeredDate DESC, ga.approvalOrder ASC")
    List<GateRequest> findAllWithDetails();

    // [Performance Optimized] DB 레벨 필터링 쿼리 (페이징 전용 - ID만 조회)
    // 권한별 필터링:
    // - ADMIN/PMO: 모든 요청 (isAdmin = true)
    // - MEASURE_OWNER: 본인이 요청한 항목만 (isMeasureOwner = true, requesterId = userId)
    // - 기타: 본인이 승인권자인 항목만 (isMeasureOwner = false, approverId = userId)
    // folderId 필터링: folderId가 있으면 해당 폴더 하위의 Measure만 조회
    @Query("SELECT DISTINCT gr.id FROM GateRequest gr " +
            "LEFT JOIN gr.gateApprovers ga " +
            "LEFT JOIN gr.measure m " +
            "WHERE (:isAdmin = true OR " +
            "       (:isMeasureOwner = true AND gr.requester.id = :userId) OR " +
            "       (:isMeasureOwner = false AND EXISTS (" +
            "           SELECT 1 FROM GateApprover ga2 " +
            "           WHERE ga2.gateRequest.id = gr.id " +
            "           AND ga2.approver.id = :userId))) " +
            "AND (:folderId IS NULL OR gr.measure.rootFolder.id = :folderId) " +
            "AND (:statusFilter IS NULL OR :statusFilter = 'all' OR gr.requestStatus.statusCode = CAST(:statusFilter AS int)) "
            +
            "AND (:startDate IS NULL OR gr.registeredDate >= :startDate) " +
            "AND (:endDate IS NULL OR gr.registeredDate <= :endDate) " +
            "AND (:searchText IS NULL OR " +
            "     LOWER(m.name) LIKE LOWER(CONCAT('%', :searchText, '%')) OR " +
            "     LOWER(m.measureId) LIKE LOWER(CONCAT('%', :searchText, '%')) OR " +
            "     (m.description IS NOT NULL AND LOWER(m.description) LIKE LOWER(CONCAT('%', :searchText, '%')))) "
            +
            "ORDER BY gr.registeredDate DESC")
    Page<Long> findFilteredIds(
            @Param("userId") String userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("isMeasureOwner") boolean isMeasureOwner,
            @Param("folderId") Long folderId,
            @Param("statusFilter") String statusFilter,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate,
            @Param("searchText") String searchText,
            Pageable pageable);

    // [Performance Optimized] 필터링된 ID 목록으로 상세 데이터 조회 (JOIN FETCH)
    @Query("SELECT DISTINCT gr FROM GateRequest gr " +
            "JOIN FETCH gr.measure m " +
            "LEFT JOIN FETCH m.creator " +
            "JOIN FETCH gr.requestStatus " +
            "LEFT JOIN FETCH gr.requester " +
            "LEFT JOIN FETCH gr.gateApprovers ga " +
            "LEFT JOIN FETCH ga.approver " +
            "LEFT JOIN FETCH ga.approvalStatus " +
            "LEFT JOIN FETCH ga.approverType " +
            "WHERE gr.id IN :ids " +
            "ORDER BY gr.registeredDate DESC, ga.approvalOrder ASC")
    List<GateRequest> findByIdsWithDetails(@Param("ids") List<Long> ids);

    // [Performance Optimized] 통합 키 정보만 조회 (개수 계산용)
    // measureId, fromGateCode, toGateCode, requestRound, registeredDate, id만 조회하여
    // 메모리 사용 최소화
    @Query("SELECT gr.id, m.id, gr.fromGateCode, gr.toGateCode, gr.requestRound, gr.registeredDate " +
            "FROM GateRequest gr " +
            "JOIN gr.measure m " +
            "WHERE (:isAdmin = true OR " +
            "       (:isMeasureOwner = true AND gr.requester.id = :userId) OR " +
            "       (:isMeasureOwner = false AND EXISTS (" +
            "           SELECT 1 FROM GateApprover ga2 " +
            "           WHERE ga2.gateRequest.id = gr.id " +
            "           AND ga2.approver.id = :userId))) " +
            "AND (:folderId IS NULL OR m.rootFolder.id = :folderId) " +
            "AND (:statusFilter IS NULL OR :statusFilter = 'all' OR gr.requestStatus.statusCode = CAST(:statusFilter AS int)) "
            +
            "AND (:startDate IS NULL OR gr.registeredDate >= :startDate) " +
            "AND (:endDate IS NULL OR gr.registeredDate <= :endDate) " +
            "AND (:searchText IS NULL OR " +
            "     LOWER(m.name) LIKE LOWER(CONCAT('%', :searchText, '%')) OR " +
            "     LOWER(m.measureId) LIKE LOWER(CONCAT('%', :searchText, '%')) OR " +
            "     (m.description IS NOT NULL AND LOWER(m.description) LIKE LOWER(CONCAT('%', :searchText, '%')))) "
            +
            "ORDER BY gr.registeredDate DESC")
    List<Object[]> findMergedKeysForCounting(
            @Param("userId") String userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("isMeasureOwner") boolean isMeasureOwner,
            @Param("folderId") Long folderId,
            @Param("statusFilter") String statusFilter,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate,
            @Param("searchText") String searchText);

    // [Perfect Pagination] Window Function을 사용한 완벽한 DB Pagination
    // 1. 각 (measure_id, from_gate_code, to_gate_code) 그룹 내에서 request_round가 높은
    // 순서(And registered_date desc)로 순위를 매김 (rn)
    // 2. rn = 1인 (즉, 그룹별 최신) 항목들 중에서 검색 조건에 맞는 것들만 필터링
    // 3. 필터링된 결과에 대해 LIMIT/OFFSET을 적용하여 페이지 단위로 ID만 조회
    @Query(value = """
            SELECT t.id
            FROM (
                SELECT gr.*,
                       ROW_NUMBER() OVER (
                           PARTITION BY gr.measure_id, gr.from_gate_code, gr.to_gate_code
                           ORDER BY gr.request_round DESC, gr.registered_date DESC
                       ) as rn,
                       m.measure_id as m_measure_id, m.name as m_name, m.root_folder_id as m_root_folder_id,
                       m.description as m_description, m.creator_id as m_creator_id, m.measure_owner as m_measure_owner
                FROM gate_requests gr
                INNER JOIN node_measures m ON gr.measure_id = m.id
                WHERE m.use_yn = true
            ) t
            WHERE t.rn = 1
            AND (:isAdmin = true OR
                 (:isMeasureOwner = true AND t.requester_id = :userId) OR
                 (:isMeasureOwner = false AND EXISTS (
                     SELECT 1 FROM gate_approvers ga
                     WHERE ga.gate_request_id = t.id
                     AND ga.approver_id = :userId))
                 )
            AND (:folderId IS NULL OR t.m_root_folder_id = :folderId)
            AND (:statusFilter IS NULL OR :statusFilter = 'all' OR t.request_status_code = CAST(:statusFilter AS UNSIGNED))
            AND (:startDate IS NULL OR t.registered_date >= :startDate)
            AND (:endDate IS NULL OR t.registered_date <= :endDate)
            AND (:searchText IS NULL OR
                 LOWER(t.m_name) LIKE LOWER(CONCAT('%', :searchText, '%')) OR
                 LOWER(t.m_measure_id) LIKE LOWER(CONCAT('%', :searchText, '%')) OR
                 (t.m_description IS NOT NULL AND LOWER(t.m_description) LIKE LOWER(CONCAT('%', :searchText, '%')))
                 )
            """, countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT gr.measure_id, gr.from_gate_code, gr.to_gate_code, gr.request_round, gr.registered_date,
                       gr.requester_id, gr.id, gr.request_status_code,
                       m.root_folder_id, m.name, m.measure_id as m_code, m.description, m.measure_owner
                FROM gate_requests gr
                INNER JOIN node_measures m ON gr.measure_id = m.id
                WHERE m.use_yn = true
            ) base_t
            INNER JOIN (
                SELECT measure_id, from_gate_code, to_gate_code, MAX(request_round) as max_round
                FROM gate_requests
                GROUP BY measure_id, from_gate_code, to_gate_code
            ) max_t ON base_t.measure_id = max_t.measure_id
                    AND base_t.from_gate_code = max_t.from_gate_code
                    AND base_t.to_gate_code = max_t.to_gate_code
                    AND base_t.request_round = max_t.max_round
            WHERE (:isAdmin = true OR
                 (:isMeasureOwner = true AND base_t.requester_id = :userId) OR
                 (:isMeasureOwner = false AND EXISTS (
                     SELECT 1 FROM gate_approvers ga
                     WHERE ga.gate_request_id = base_t.id
                     AND ga.approver_id = :userId))
                 )
            AND (:folderId IS NULL OR base_t.root_folder_id = :folderId)
            AND (:statusFilter IS NULL OR :statusFilter = 'all' OR base_t.request_status_code = CAST(:statusFilter AS UNSIGNED))
            AND (:startDate IS NULL OR base_t.registered_date >= :startDate)
            AND (:endDate IS NULL OR base_t.registered_date <= :endDate)
            AND (:searchText IS NULL OR
                 LOWER(base_t.name) LIKE LOWER(CONCAT('%', :searchText, '%')) OR
                 LOWER(base_t.m_code) LIKE LOWER(CONCAT('%', :searchText, '%')) OR
                 (base_t.description IS NOT NULL AND LOWER(base_t.description) LIKE LOWER(CONCAT('%', :searchText, '%')))
                 )
            """, nativeQuery = true)
    Page<Long> findFilteredIdsWithRowNumber(
            @Param("userId") String userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("isMeasureOwner") boolean isMeasureOwner,
            @Param("folderId") Long folderId,
            @Param("statusFilter") String statusFilter,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate,
            @Param("searchText") String searchText,
            Pageable pageable);
}
