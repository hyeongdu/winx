package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;

/**
 * 레벨 상승 가능 여부(정보값 충족) 조회 Port.
 * measure 쪽에 "레벨 상승해도 되는 정보값을 다 받아왔는지" 확인 요청 후 해당 measure entity 반환.
 * measure 없음 / 레벨 불일치 / 정보값 미비 시 Adapter에서 예외 발생.
 */
public interface MeasureLevelUpEligibilityQueryPort {

    /**
     * 레벨 상승해도 되는 정보값을 다 받아왔는지 확인.
     * Port에서 기대 레벨(fromMeasureLevelCode) 검증 및 레벨별 정보값 검사 후, 충족 시 measure 반환.
     *
     * @param nodeMeasureId       node_measure.id
     * @param fromMeasureLevelCode 기대하는 현재 measure 레벨(00~03). Port에서 해당 레벨 검증 및 레벨별 정보값 검사.
     * @return 정보값 충족 시 해당 measure entity
     */
    NodeMeasureDto getMeasureIfEligibleForLevelUp(Long nodeMeasureId, String fromMeasureLevelCode);
}
