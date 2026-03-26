package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
import java.util.Map;

public interface TaskPlanDateUpdateUseCase {

    /**
     * 수정·추가된 Task Plan만 계획일 연동 (Map 기반).
     * key=taskPlanId, value=prev(null이면 신규)/current. action·startDate·endDate 변경 건만 포함.
     *
     * @param changes taskPlanId → (prev, current) 맵. 신규: prev=null, 수정: prev/current 모두 존재
     */
    void updateTaskPlanDate(Long measureId, Map<Long, TaskPlanDateChangeDto> changes);
}
