package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 승인 목록 동적 조회 Repository.
 * <p>
 * MeasureApproval을 NodeMeasure, MeasureLevelApproval과 조인하여 필터(사업·본인 Measure·상태·타입 등) 조건으로 페이징 조회.
 * 비활성(is_active=false) Measure·Dropped(measure_status_code) Measure에 연결된 승인 건은 제외.
 * 요청취소(approval_status_code=02) 건은 항상 WHERE 조건으로 제외.
 * </p>
 */
public interface MeasureApprovalListQueryRepository {

    /**
     * 필터·페이징·정렬에 맞는 MeasureApproval 엔티티 페이지 조회.
     *
     * @param pageable 페이징·정렬 (지원: a.requestDate 등)
     * @param filter   businessIds, restrictToMyMeasures, contextUserId, measureIds, approvalStatusCodes 등
     * @return 승인 엔티티 페이지 (요청취소 제외)
     */
    Page<MeasureApproval> findAll(Pageable pageable, ApprovalListQueryFilter filter);

    /**
     * 필터에 맞는 MeasureApproval 전체 목록 조회 (페이징 없음). 엑셀 등 내보내기용.
     * 정렬: requestDate 내림차순.
     *
     * @param filter businessId, restrictToMyMeasures, contextUserId, 기타 필터
     * @return 승인 엔티티 목록 (요청취소 제외)
     */
    List<MeasureApproval> findAllForExport(ApprovalListQueryFilter filter);

    /**
     * 사업·연도·승인대상자 기준 요청(REQUEST) 상태 승인 건수.
     *
     * @param businessId      사업 ID
     * @param year            연도 (measure startYear~endYear 포함)
     * @param approverUserId  승인 대상자 사용자 ID
     * @return 건수
     */
    long countPendingApprovalsForApprover(Long businessId, Integer year, Long approverUserId);
}
