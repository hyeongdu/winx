package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureOwnerTransferApprovalItemDto;
import java.util.List;
import java.util.Map;

/**
 * Measure 목록에 대한 권한이관 승인 정보 일괄 조회 UseCase.
 * <p>
 * businessId, 권한이관코드(02), measureOwner 파라미터로 호출.
 * measureOwner가 null이면 measureOwner 필터 없이 조회하여 nodemeasure 서비스에서 조합.
 * </p>
 */
public interface MeasureOwnerTransferApprovalInfoUseCase {

    /**
     * Measure ID 목록에 대한 권한이관 승인 정보 조회.
     *
     * @param businessId       사업 ID (필수)
     * @param approvalTypeCode 권한이관 코드 (예: "02")
     * @param measureIds       조회 대상 Measure ID 목록
     * @param measureOwner     Measure Owner ID (null이면 필터 없음)
     * @return measureId → 권한이관 승인 정보 (가장 최근 건 기준). 해당 measure에 권한이관 승인 건이 없으면 맵에 없음.
     */
    Map<Long, MeasureOwnerTransferApprovalItemDto> getApprovalInfo(
            Long businessId,
            String approvalTypeCode,
            List<Long> measureIds,
            Long measureOwner);
}
