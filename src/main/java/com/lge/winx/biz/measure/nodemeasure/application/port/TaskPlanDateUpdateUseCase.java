package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;

import java.util.List;
import java.util.Map;

public interface TaskPlanDateUpdateUseCase {

    /**
     * 수정·추가된 Task Plan만 계획일 연동 (Map 기반).
     * key=taskPlanId, value=prev(null이면 신규)/current. action·startDate·endDate 변경 건만 포함.
     *
     * @param changes taskPlanId → (prev, current) 맵. 신규: prev=null, 수정: prev/current 모두 존재
     */
    void updateTaskPlanDate(Long measureId, Map<Long, TaskPlanDateChangeDto> changes);

    /**
     * MeasureTask의 계획 시작일/종료일을 업데이트하고 이력을 기록합니다.
     * IL2이상 사용 가능. (레거시: 내부에서 Map 구성 후 updateTaskPlanDate(measureId, changes) 호출 예정)
     *
     * @param taskPlanList 업데이트 대상 Measure ID, Tracking ID, 계획 시작일, 계획 종료일 DTO
     */
    void updateTaskPlanDate(Long measureId, List<TaskPlanItemRequest> taskPlanList);
}
