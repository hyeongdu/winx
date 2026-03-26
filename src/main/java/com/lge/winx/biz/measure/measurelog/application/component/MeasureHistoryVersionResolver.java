package com.lge.winx.biz.measure.measurelog.application.component;

import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MeasureHistoryVersionResolver {

    private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
    private final MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;

    public int nextPotentialVersion(Long nodeMeasureId) {
        return measurePotentialHistoryQueryPort.findMaxVersionByNodeMeasureId(nodeMeasureId)
                .map(v -> v + 1)
                .orElse(0);
    }

    public int nextTaskVersion(Long nodeMeasureId) {
        return measureTaskHistoryQueryPort.findMaxVersionByNodeMeasureId(nodeMeasureId)
                .map(v -> v + 1)
                .orElse(0);
    }
}
