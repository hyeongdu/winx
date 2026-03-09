package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

/**
 * Measure 1건 종료(Complete) 처리 UseCase.
 * 상태 변경 후 measure / measure_log / measure_history / system_log 기록.
 */
public interface MeasureListCompleteSingleUseCase {

    void process(NodeMeasure measure);
}
