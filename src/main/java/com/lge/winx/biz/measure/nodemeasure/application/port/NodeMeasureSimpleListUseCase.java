package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureSimpleItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureOptionResponse;
import java.util.List;

/**
 * Measure 간단 목록 조회 (id, trackingId, name).
 * businessId 필수, year / isActive / keyword 선택.
 */
public interface NodeMeasureSimpleListUseCase {

    /**
     * 조건에 맞는 measure의 id, trackingId, name 목록 반환.
     *
     * @param businessId 사업 ID (필수)
     * @param year       연도 (선택, 해당 연도가 startYear~endYear에 포함되는 measure만)
     * @param isActive   사용 여부 (선택, null이면 조건 미적용)
     * @param keyword    검색어 (선택, null/공백이면 미적용. name 또는 trackingId에 포함된 경우만)
     * @return id, trackingId, name 목록
     */
    List<NodeMeasureSimpleItemResponse> getMeasureByKeyword(Long businessId, Integer year, Boolean isActive,
            String keyword);

    /**
     * Measure 콤보박스 옵션 조회 (전체 활성 Measure 대상).
     *
     * @return no, trackingId, name 목록
     */
    List<NodeMeasureOptionResponse> getMeasureOptions();
}
