package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTaskHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import org.springframework.stereotype.Component;

/**
 * measure_task_history 매핑:
 * Task 저장 시점의 데이터를 history에 기록하고, is_changed_* 로 변경 여부를 구분.
 */
@Component
public class MeasureTaskHistoryMapper {

    public MeasureTaskHistory toEntity(MeasureTaskHistoryCreateCommand command) {
        MeasureTaskHistory history = new MeasureTaskHistory();
        history.setMeasureTaskId(command.getMeasureTaskId());
        history.setNodeMeasureId(command.getNodeMeasureId());
        history.setVersion(command.getVersion());
        history.setTrackingId(command.getTrackingId());
        history.setAction(command.getAction());
        history.setTaskStatusCode(command.getTaskStatusCode());
        history.setStartDate(command.getStartDate());
        history.setEndDate(command.getEndDate());
        history.setPlanStartDate(command.getPlanStartDate());
        history.setPlanEndDate(command.getPlanEndDate());
        history.setDiffEndDay(command.getDiffEndDay());
        history.setRemarks(command.getRemarks());
        history.setIsChanged(command.isChanged());
        history.setIsChangedAction(command.isChangedAction());
        history.setIsChangedTaskStatusCode(command.isChangedTaskStatusCode());
        history.setIsChangedStartDate(command.isChangedStartDate());
        history.setIsChangedEndDate(command.isChangedEndDate());
        history.setIsChangedDiffEndDay(command.isChangedDiffEndDay());
        history.setIsChangedRemarks(command.isChangedRemarks());
        history.setIsChangedPlanStartDate(command.isChangedPlanStartDate());
        history.setIsChangedPlanEndDate(command.isChangedPlanEndDate());
        history.setRegId(command.getRegId());
        history.setRegDtm(command.getRegDtm());
        return history;
    }
}
