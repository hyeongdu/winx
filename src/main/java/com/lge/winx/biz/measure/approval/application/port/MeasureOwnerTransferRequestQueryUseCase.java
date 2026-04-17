package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import java.util.List;
import java.util.Optional;

/**
 * 권한이관 승인 요청(REQUEST) 상태인 건만 목록 조회.
 * PMO/ADMIN은 measureOwner=null로 전체, 그 외는 measureOwner=contextUserId로 본인 Measure만.
 */
public interface MeasureOwnerTransferRequestQueryUseCase {

    /**
     * 사업 내 권한이관 요청 중인 건 목록.
     *
     * @param businessId     사업 ID (필수)
     * @param measureOwnerId Measure Owner ID (null이면 사업 전체, 아니면 해당 Owner의 Measure만)
     * @return approvalId, measureId, measureTrackingId, measureName, measureOwnerId, toOwnerId, requestDate 목록
     */
    List<OwnerTransferRequestItemDto> getRequestList(Long businessId, Long measureOwnerId);

    /**
     * 권한이관 승인 요청(REQUEST) 상태인 건을 approval ID로 단건 조회.
     */
    Optional<OwnerTransferRequestItemDto> getRequestByApprovalId(Long approvalId);
}
