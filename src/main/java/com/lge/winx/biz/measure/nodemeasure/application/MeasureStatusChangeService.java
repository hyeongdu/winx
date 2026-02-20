package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStatusChangeUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStatusChangeHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 상태 변경 UseCase 구현.
 * node_measure.measure_status_code 갱신 후 node_measure_history에 스냅샷을 적재한다.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureStatusChangeService implements MeasureStatusChangeUseCase {

    private final MeasureStatusPort measureStatusPort;
    private final MeasureStatusChangeHistoryUseCase measureStatusChangeHistoryUseCase;

    @Override
    public void changeStatus(Long nodeMeasureId, String measureStatusCode) {
        // measure drop 수행
        measureStatusPort.updateMeasureStatusCode(nodeMeasureId, measureStatusCode);
        // 히스토리에 insert
        measureStatusChangeHistoryUseCase.saveMeasureStatusChangeToHistory(nodeMeasureId);
    }
}
