package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferListResponse;
import org.springframework.data.domain.Page;

/**
 * Measure 소유자 이관 대상 목록 조회 UseCase.
 * <p>
 * One use case = one method.
 * </p>
 */
public interface MeasureOwnerTransferListUseCase {

    /**
     * 권한 이관 대상 Measure 목록 조회.
     * 요청자가 PMO/ADMIN이면 해당 사업의 IS_ACTIVE=TRUE인 Measure 전체, 그 외에는 contextUser가 measureOwnerId인 Measure만.
     *
     * @param request nodeBusinessId 필수, keyword/nodeType/nodeId 선택
     * @return 페이징된 목록 (MEASURE_ID, MEASURE_TRACKING_ID, MEASURE_NAME, 모듈/워크스트림/프로젝트/이니셔티브명, 현재 OWNER, 레벨/게이트명, 상태, 승인정보, 권한이관 요청중 여부)
     */
    Page<MeasureOwnerTransferListResponse> getList(MeasureOwnerTransferListRequest request);
}
