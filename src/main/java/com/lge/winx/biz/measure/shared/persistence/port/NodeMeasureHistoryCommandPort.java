package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;

public interface NodeMeasureHistoryCommandPort {

    Long save(NodeMeasureHistoryCreateCommand command, String regId);

    /** 변경 이력 전용 (버전 없음, is_changed_* 반영) */
    Long saveChangeRecord(NodeMeasureHistoryChangeCommand command, String regId);
}
