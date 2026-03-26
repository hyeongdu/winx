package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelChangeHistoryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * measure 레벨 변경 시 node_measure_history에 변경 이력 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureLevelChangeHistoryService implements MeasureLevelChangeHistoryUseCase {

    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;

    /**
     * measure 레벨 변경 이력을 node_measure_history에 저장한다.
     * 호출 전 node_measure.measure_level_code는 이미 변경된 상태여야 한다.
     *
     * @param nodeMeasureId    node_measure.id
     * @param measureLevelCode 변경된 measure_level_code (이력에 기록할 값)
     */
    @Override
    public void changeLevel(Long nodeMeasureId, String measureLevelCode) {
        measureUnifiedLogUseCase.levelChangedLog(nodeMeasureId, measureLevelCode);
    }
}
