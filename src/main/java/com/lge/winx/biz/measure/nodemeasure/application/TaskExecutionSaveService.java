package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTaskHistoryCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasureTaskHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.ComTaskChangeTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskExecutionSaveService implements TaskExecutionSaveUseCase {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;
    private final MeasureTaskHistoryCommandPort measureTaskHistoryCommandPort;
    private final MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;
    private final MeasureTaskHistoryMapper measureTaskHistoryMapper;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureLogCommandPort measureLogCommandPort;

    @Override
    public void saveTasks(SaveTaskExecutionRequest request) {
        Long nodeMeasureId = request.getNodeMeasureId();
        String userId = ContextInfoUtil.getContextMemberNoToString();

        int taskSize = request.getTasks() != null ? request.getTasks().size() : 0;
        log.info("saveExecutionTasks request: requesterId={}, nodeMeasureId={}, taskSize={}", userId, nodeMeasureId,
                taskSize);

        LocalDateTime now = AppClock.nowDateTime();

        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));

        if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        // 현재 활성 Task/Plan 목록을 Map으로 변환 (루프 내 N+1 방지)
        Map<Long, MeasureTask> taskMap = measureTaskQueryPort
                .findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .collect(Collectors.toMap(MeasureTask::getId, t -> t));

        for (SaveTaskExecutionItemRequest item : request.getTasks()) {
            MeasureTask task = getValidTask(taskMap, item.getId());
            processTaskExecution(task, measure, item, userId, now);
        }
    }

    /**
     * 요청 항목 1건에 대한 Task 업데이트 + 이력 저장 처리.
     *
     * Command를 먼저 생성하여 isChanged 플래그가 원본 값 기준으로 계산되도록 보장.
     */
    private void processTaskExecution(
            MeasureTask task,
            NodeMeasure measure,
            SaveTaskExecutionItemRequest item,
            String userId,
            LocalDateTime now) {
        Integer diffEndDay = calcDiffEndDay(task.getPlanEndDate(), item.getActFcEndDate());

        int version = measureTaskHistoryQueryPort
                .findMaxVersionByMeasureTaskId(task.getId())
                .map(v -> v + 1)
                .orElse(1);

        String changeTypeCode = (version == 1)
                ? ComTaskChangeTypeCode.INITIAL_REGISTRATION.getCode()
                : ComTaskChangeTypeCode.UPDATE.getCode();

        // ⬇ Command는 task 업데이트 전에 생성 (isChanged 원본 비교)
        MeasureTaskHistoryCreateCommand command = MeasureTaskHistoryCreateCommand.of(task, item, version, diffEndDay,
                changeTypeCode, userId, now);

        // Task 필드 업데이트 및 저장
        applyTaskUpdate(task, item, diffEndDay, userId, now);
        measureTaskCommandPort.save(task);

        // 이력 저장
        MeasureTaskHistory savedHistory = measureTaskHistoryCommandPort
                .save(measureTaskHistoryMapper.toEntity(command));

        // 공통 로그 기록 (최초 이력이면 CREATE, 아니면 UPDATE)
        String logTypeCode = (version == 1)
                ? ComMeasureLogTypeCode.TASK_CREATE.getCode()
                : ComMeasureLogTypeCode.TASK_UPDATE.getCode();

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.TASK.getCode(),
                logTypeCode,
                savedHistory.getId());
    }

    /** 요청 ID에 해당하는 활성 Task 반환. 없으면 예외. */
    private MeasureTask getValidTask(Map<Long, MeasureTask> taskMap, Long id) {
        MeasureTask task = taskMap.get(id);
        if (task == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        return task;
    }

    /** act/fc 종료일과 plan 종료일 사이의 일수 차이 계산. planEndDate 또는 날짜가 없으면 null. */
    private Integer calcDiffEndDay(LocalDate planEndDate, LocalDate actFcEndDate) {
        if (actFcEndDate != null && planEndDate != null) {
            return (int) ChronoUnit.DAYS.between(planEndDate, actFcEndDate);
        }
        return null;
    }

    /** Task 필드를 요청 값으로 업데이트. */
    private void applyTaskUpdate(
            MeasureTask task,
            SaveTaskExecutionItemRequest item,
            Integer diffEndDay,
            String userId,
            LocalDateTime now) {
        task.setAction(item.getAction());
        task.setTaskStatusCode(item.getTaskStatusCode());
        task.setStartDate(item.getActFcStartDate());
        task.setEndDate(item.getActFcEndDate());
        task.setDiffEndDay(diffEndDay);
        task.setRemarks(item.getRemarks());
        task.setUpdId(userId);
        task.setUpdDtm(now);
    }
}
