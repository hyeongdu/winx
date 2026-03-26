package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureVersionZeroSaveUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * node_measure → node_measure_history version 0 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureVersionZeroSaveService implements NodeMeasureVersionZeroSaveUseCase {

    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;

    @Override
    public void saveVersionZero(Long nodeMeasureId) {
        measureUnifiedLogUseCase.createMeasureInfoLog(nodeMeasureId);
    }
}
