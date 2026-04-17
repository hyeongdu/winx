package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;

/**
 * 이관 신청 단건 조회 (approvalId 기준). 역할·Measure Owner 기준 추가 권한 분기 없음.
 */
public interface MeasureOwnerTransferRequestItemUseCase {

    /**
     * @param nodeBusinessId 요청 사업 ID — DB 조회 결과의 사업과 일치해야 함
     */
    MeasureOwnerTransferRequestItemResponse getByApprovalId(Long nodeBusinessId, Long approvalId, String lang);
}
