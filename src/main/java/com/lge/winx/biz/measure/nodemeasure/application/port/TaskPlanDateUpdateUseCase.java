package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.UpdateTaskPlanDateRequest;

import java.util.List;

public interface TaskPlanDateUpdateUseCase {

    /**
     * MeasureTask의 계획 시작일/종료일을 업데이트하고 이력을 기록합니다.
     * IL2이상 사용 가능
     * Measure 조회 후 Req의 planStartDate, planEndDate와 비교해 다를 경우 Update 후 이력 저장
     * 같은 경우 종료
     *
     * @param taskPlanList 업데이트 대상 Measure ID, Tracking ID, 계획 시작일, 계획 종료일 DTO
     */
    void updateTaskPlanDate(Long measureId, List<TaskPlanItemRequest> taskPlanList);
}
