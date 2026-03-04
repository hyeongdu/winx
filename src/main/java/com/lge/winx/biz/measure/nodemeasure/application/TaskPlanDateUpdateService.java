package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.measureLog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.UpdateTaskPlanDateRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskPlanDateUpdateUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskPlanDateUpdateService implements TaskPlanDateUpdateUseCase {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final TaskHistoryLogSaveUseCase taskHistoryLogSaveUseCase;

    @Override
    public void updateTaskPlanDate(Long measureId, List<TaskPlanItemRequest> taskPlanList) {
/*        Long measureId = request.getMeasureId();
        String userId = ContextInfoUtil.getContextMemberNoToString();

        log.info("updateTaskPlanDate request: requesterId={}, measureId={}, trackingId={}",
                userId, measureId, request.getTrackingId());

        LocalDateTime now = AppClock.nowDateTime();

        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + measureId));

        if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        MeasureTask task = measureTaskQueryPort
                .findActiveByNodeMeasureIdAndTrackingId(measureId, request.getTrackingId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Active Task not found"));

        // 변경된 사항이 없으면 무시
        if (request.getPlanStartDate().equals(task.getPlanStartDate()) &&
                request.getPlanEndDate().equals(task.getPlanEndDate())) {
            log.info("Plan dates are identical. No update performed for measureId={}, trackingId={}", measureId,
                    request.getTrackingId());
            return;
        }

        // 1. Task 이력 및 로그 Usecase 위임
        SaveTaskHistoryRequest historyRequest = SaveTaskHistoryRequest.fromPlanDateUpdate(
                request, task.getAction(), task.getTaskStatusCode(), task.getStartDate(), task.getEndDate(),
                task.getRemarks());
        taskHistoryLogSaveUseCase.saveTaskHistoryAndLog(task, historyRequest, measure, null, userId, now);

        // 2. Task 필드 업데이트 및 저장
        task.setPlanStartDate(request.getPlanStartDate());
        task.setPlanEndDate(request.getPlanEndDate());
        task.setUpdId(userId);
        task.setUpdDtm(now);

        measureTaskCommandPort.save(task);*/
    }
}
