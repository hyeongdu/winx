package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureOwnerTransferApprovalItemDto;
import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 권한이관 승인 정보 조회 Port.
 * <p>
 * businessId, 권한이관코드, measureIds, measureOwner(optional)로 조회.
 * measureOwner가 null이면 필터 없이 조회.
 * </p>
 */
public interface MeasureOwnerTransferApprovalQueryPort {

    /**
     * Measure별 최신 권한이관 승인 정보 조회 (measureId → DTO).
     *
     * @param businessId       사업 ID
     * @param approvalTypeCode 권한이관 코드 ("02")
     * @param measureIds       Measure ID 목록
     * @param measureOwnerId   Measure Owner ID (null이면 필터 없음)
     * @return measureId → 승인 정보 (해당 measure에 권한이관 승인 건이 없으면 맵에 없음)
     */
    Map<Long, MeasureOwnerTransferApprovalItemDto> findLatestByBusinessAndTypeAndMeasureIds(
            Long businessId,
            String approvalTypeCode,
            List<Long> measureIds,
            Long measureOwnerId);

    /**
     * 권한이관 승인 요청(REQUEST) 상태인 건만 조회. measureOwnerId null이면 전체, 아니면 해당 Owner만.
     */
    List<OwnerTransferRequestItemDto> findRequestOwnerTransfer(Long businessId, Long measureOwnerId);

    Optional<OwnerTransferRequestItemDto> findRequestOwnerTransferByApprovalId(Long approvalId);
}
