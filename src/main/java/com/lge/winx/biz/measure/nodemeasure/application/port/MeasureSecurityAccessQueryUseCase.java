package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityAccessResponse;

/**
 * Measure 보안·열람 가능 여부 조회 (프론트 표시용).
 * <p>
 * {@link com.lge.winx.shared.contextinfo.ContextInfoUtil} 기준 현재 사용자로 판단한다.
 */
public interface MeasureSecurityAccessQueryUseCase {

    /**
     * @param businessId 요청 사업 ID (Measure 소속과 일치해야 함)
     * @param measureId  node_measure.id
     * @return {@code isSecure}: 보안 플래그, {@code viewerHasReadPermission}: 비보안이면 항상 true, 보안이면 Staffing·reader 여부
     */
    MeasureSecurityAccessResponse getCurrentUserAccess(Long businessId, Long measureId);
}
