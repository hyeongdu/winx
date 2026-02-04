package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 전체 승인 요청 조회 UseCase (Approval Query).
 * <p>
 * 사업 소속 검증 및 PMO/Admin 여부에 따른 조회 범위 제한 후, 승인 목록을 페이징하여 반환.
 * 요청취소(approval_status_code=02) 건은 Port/Adapter 단에서 조회 대상에서 제외된다.
 * </p>
 */
public interface MeasureApprovalApprovalQueryUseCase {

    /**
     * 승인 목록 조회. 비즈니스 접근 권한 검증 후 필터·페이징 적용.
     *
     * @param request  필터(businessId 필수, 그 외 선택)
     * @param pageable Controller에서 바인딩된 페이징·정렬
     * @return 승인 목록 한 행 DTO의 페이지
     */
    Page<ApprovalListItemDto> getAllApprovals(ApprovalListRequest request, Pageable pageable);
}
