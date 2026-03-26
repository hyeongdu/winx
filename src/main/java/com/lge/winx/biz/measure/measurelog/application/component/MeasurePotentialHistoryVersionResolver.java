package com.lge.winx.biz.measure.measurelog.application.component;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** node_measure(측정) 단위로 potential history 버전을 맞춘다. */
@Component
@RequiredArgsConstructor
public class MeasurePotentialHistoryVersionResolver {

    private final MeasureHistoryVersionResolver measureHistoryVersionResolver;

    /**
     * 해당 measure에 속한 모든 potential 이력의 최대 버전 + 1.
     * 이력이 전혀 없으면 0.
     */
    public int nextVersionForMeasure(Long nodeMeasureId) {
        // TODO: migrate callers to MeasureHistoryVersionResolver.
        return measureHistoryVersionResolver.nextPotentialVersion(nodeMeasureId);
    }
}
