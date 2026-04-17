package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import java.util.List;
import java.util.Optional;

/**
 * 권한이관 승인 정보 목록 조회용 Repository.
 * <p>
 * businessId, approvalTypeCode, measureIds, measureOwner(optional) 조건으로
 * 해당 Measure들의 권한이관 승인 건을 requestDate 내림차순으로 조회.
 * </p>
 */
public interface MeasureOwnerTransferApprovalQueryRepository {

    /**
     * 사업·타입·Measure 목록·(선택) measureOwner 조건에 맞는 권한이관 승인 건 조회.
     * measureOwner가 null이면 measureOwner 필터 없음.
     * 반환 목록은 requestDate 내림차순 (measure별 최신 건은 호출부에서 measureId 기준 첫 건으로 취함).
     *
     * @param businessId       사업 ID
     * @param approvalTypeCode 권한이관 코드 ("02")
     * @param measureIds       Measure ID 목록 (비어 있으면 빈 목록 반환)
     * @param measureOwnerId   Measure Owner ID (null이면 필터 없음)
     * @return 조건에 맞는 MeasureApproval 목록 (requestDate 내림차순)
     */
    List<MeasureApproval> findForOwnerTransferInfo(
            Long businessId,
            String approvalTypeCode,
            List<Long> measureIds,
            Long measureOwnerId);

    /**
     * 권한이관(02) 승인 요청(00) 상태인 건만 조회. Measure는 해당 사업·isActive=true.
     * measureOwnerId가 null이면 전체, 아니면 해당 Owner의 Measure만.
     *
     * @return {@link OwnerTransferRequestItemDto} 목록 (필드 순서는 DTO 전체 인자 생성자와 동일)
     */
    List<OwnerTransferRequestItemDto> findRequestOwnerTransfer(Long businessId, Long measureOwnerId);

    /**
     * 권한이관(02) 승인 요청(00) 상태인 건을 approval ID로 단건 조회.
     *
     * @return 조건에 맞는 건이 없으면 empty
     */
    Optional<OwnerTransferRequestItemDto> findRequestOwnerTransferByApprovalId(Long approvalId);
}
