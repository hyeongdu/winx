package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;
import java.util.List;

/**
 * 이관 신청 요청 중인 목록 조회 (페이지네이션 없음).
 * PMO/ADMIN은 해당 사업 IS_ACTIVE=TRUE 전체, 그 외는 요청자가 measureOwnerId인 데이터만.
 */
public interface MeasureOwnerTransferRequestListUseCase {

    /**
     * 권한이관 승인 요청(REQUEST) 상태인 Measure 목록.
     *
     * @param nodeBusinessId 사업 ID (필수)
     * @return measureId, measureTrackingId, measureName, measureOwnerId, measureOwnerName, 신청일
     */
    List<MeasureOwnerTransferRequestItemResponse> getRequestList(Long nodeBusinessId, String lang);
}
