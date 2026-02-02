package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelUpPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * Measure 레벨 상승 Adapter (스텁).
 * PLAN 승인 완료 시: 레벨 상승(→02) + IMPLEMENTATION 데이터 입력 요청.
 * 다른 개발자가 Port/Adapter 구현 예정.
 */
@Slf4j
@Repository
public class MeasureLevelUpAdapter implements MeasureLevelUpPort {

    @Override
    public void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode) {
        // TODO: measure 레벨 상승 요청 연동
        log.debug("requestLevelUp nodeMeasureId={} toMeasureLevelCode={} (stub)", nodeMeasureId, toMeasureLevelCode);
    }

    @Override
    public void requestImplementationDataInput(Long nodeMeasureId) {
        // TODO: measure에 IMPLEMENTATION 데이터 입력 요청 연동 (PLAN 승인 완료 시 호출)
        log.debug("requestImplementationDataInput nodeMeasureId={} (stub)", nodeMeasureId);
    }
}
