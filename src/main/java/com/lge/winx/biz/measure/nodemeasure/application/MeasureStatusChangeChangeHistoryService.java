package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStatusChangeHistoryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * measure 상태 변경 시 node_measure_history에 변경 이력 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureStatusChangeChangeHistoryService implements MeasureStatusChangeHistoryUseCase {

    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;

    @Override
    public void saveMeasureStatusChangeToHistory(Long nodeMeasureId) {
        measureUnifiedLogUseCase.changeMeasureStatusLog(nodeMeasureId);
    }
}
