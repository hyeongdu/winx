package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.MeasureLevelUpPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * Measure 레벨 상승 Adapter.
 * 레벨 반영 시 node_measure.measure_level_code 갱신. IL1(01)인 경우 measure_status_code를 START(00)로 설정.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MeasureLevelUpAdapter implements MeasureLevelUpPort {

    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Override
    public void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode) {
        nodeMeasureJpaRepository.findById(nodeMeasureId).ifPresent(measure -> {
            measure.setMeasureLevelCode(toMeasureLevelCode);
            if (MeasureLevelCode.IL1.getCode().equals(toMeasureLevelCode)) {
                measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
            }
            measure.setUpdId(ContextInfoUtil.getContextUser().id());
            measure.setUpdDtm(AppClock.nowDateTime());
            nodeMeasureJpaRepository.save(measure);
        });
    }

    @Override
    public void requestImplementationDataInput(Long nodeMeasureId) {
        // TODO: measure에 IMPLEMENTATION 데이터 입력 요청 연동 (01→02 PLAN 승인 완료 시)
        log.debug("requestImplementationDataInput nodeMeasureId={} (stub)", nodeMeasureId);
    }
}
