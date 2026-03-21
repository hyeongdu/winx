package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.MeasureLevelUpPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * Measure 레벨 상승 Adapter.
 * 레벨 반영만 담당. 상태 반영은 {@link MeasureStatusAdapter}.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MeasureLevelUpAdapter implements MeasureLevelUpPort {

    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Override
    public void updateMeasureLevelCode(Long nodeMeasureId, String toMeasureLevelCode) {
        int updated = nodeMeasureJpaRepository.updateMeasureLevelCodeById(
                nodeMeasureId,
                toMeasureLevelCode,
                ContextInfoUtil.getContextUser().id(),
                AppClock.nowDateTime());
        if (updated == 0) {
            log.warn("updateMeasureLevelCode: no row | nodeMeasureId={} toCode={}", nodeMeasureId, toMeasureLevelCode);
        }
    }
}
