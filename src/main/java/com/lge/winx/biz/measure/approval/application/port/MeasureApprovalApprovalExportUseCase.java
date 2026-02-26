package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;

import java.util.List;

/**
 * 승인 목록 전체 조회 UseCase (엑셀 등 내보내기용).
 * <p>
 * 동일 필터·권한 검증으로 페이징 없이 전체 목록을 반환. 클라이언트에서 JSON → 엑셀 변환.
 * </p>
 */
public interface MeasureApprovalApprovalExportUseCase {

    /**
     * 승인 목록 전체 조회. 비즈니스 접근 권한 검증 후 필터 적용, 페이징 없음.
     *
     * @param request 필터(businessId 필수, 그 외 선택)
     * @return 승인 목록 DTO 목록
     */
    List<ApprovalListItemDto> getAllApprovalsForExport(ApprovalListRequest request);
}
