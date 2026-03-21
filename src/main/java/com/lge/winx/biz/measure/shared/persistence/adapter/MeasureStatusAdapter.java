package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * Measure 상태 코드 반영 Adapter.
 * START / DROP / COMPLETED 등 measure_status_code 갱신.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MeasureStatusAdapter implements MeasureStatusPort {

    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Override
    public void updateMeasureStatusCode(Long nodeMeasureId, String measureStatusCode) {
        int updated = nodeMeasureJpaRepository.updateMeasureStatusCodeById(
                nodeMeasureId,
                measureStatusCode,
                ContextInfoUtil.getContextUser().id(),
                AppClock.nowDateTime());
        if (updated == 0) {
            log.warn("updateMeasureStatusCode: no row | nodeMeasureId={} status={}", nodeMeasureId, measureStatusCode);
        }
    }
}
