package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.measureLog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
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
import java.util.Map;
import java.util.Optional;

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
        public void updateTaskPlanDate(Long measureId, Map<Long, TaskPlanDateChangeDto> changes) {
                // TODO: 나중에 구현. 수정·추가 건만 action/startDate/endDate 기준으로 전달됨.
                if (changes != null && !changes.isEmpty()) {
                        log.info("updateTaskPlanDate(by changes): measureId={}, count={}", measureId, changes.size());
                }
        }

        @Override
        public void updateTaskPlanDate(Long measureId, List<TaskPlanItemRequest> taskPlanList) {
                String userId = ContextInfoUtil.getContextMemberNoToString();

                log.info("updateTaskPlanDate request: requesterId={}, measureId={}, taskCount={}",
                                userId, measureId, taskPlanList != null ? taskPlanList.size() : 0);

                LocalDateTime now = AppClock.nowDateTime();

                NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                                                "id: " + measureId));

                if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                if (taskPlanList == null || taskPlanList.isEmpty()) {
                        return;
                }

                for (TaskPlanItemRequest item : taskPlanList) {
                        processTaskPlanItem(measureId, item, measure, userId, now);
                }
        }

        private void processTaskPlanItem(Long measureId, TaskPlanItemRequest item,
                        NodeMeasure measure, String userId, LocalDateTime now) {

                Optional<MeasureTask> taskOpt = measureTaskQueryPort
                                .findActiveByNodeMeasureIdAndTrackingId(measureId, item.getTrackingId());

                if (taskOpt.isEmpty()) {
                        // 조회 결과 없음 → 신규 등록 (INSERT)
                        log.info("Task not found. Inserting new task. measureId={}, trackingId={}", measureId,
                                        item.getTrackingId());
                        MeasureTask newTask = new MeasureTask();
                        newTask.setNodeMeasureId(measureId);
                        newTask.setTrackingId(item.getTrackingId());
                        newTask.setPlanStartDate(item.getStartDate());
                        newTask.setPlanEndDate(item.getEndDate());
                        newTask.setAction(item.getName());
                        newTask.setRemarks(item.getRemarks());
                        newTask.setIsActive(true);
                        newTask.setRegId(userId);
                        newTask.setRegDtm(now);
                        measureTaskCommandPort.save(newTask);
                        return;
                }

                MeasureTask task = taskOpt.get();

                // planStart, planEnd 모두 동일하면 변경 없음 → 스킵
                boolean startSame = item.getStartDate() == null
                                ? task.getPlanStartDate() == null
                                : item.getStartDate().equals(task.getPlanStartDate());
                boolean endSame = item.getEndDate() == null
                                ? task.getPlanEndDate() == null
                                : item.getEndDate().equals(task.getPlanEndDate());

                if (startSame && endSame) {
                        log.info("Plan dates unchanged. Skipping. measureId={}, trackingId={}", measureId,
                                        item.getTrackingId());
                        return;
                }

                // 변경 있음 → 이력 로그 저장 후 Task 업데이트
                SaveTaskHistoryRequest historyRequest = SaveTaskHistoryRequest.fromPlanDateUpdate(
                                item, task.getAction(), task.getTaskStatusCode(),
                                task.getStartDate(), task.getEndDate(), task.getRemarks());
                taskHistoryLogSaveUseCase.saveTaskHistoryAndLog(task, historyRequest, measure, null, userId, now);

                task.setPlanStartDate(item.getStartDate());
                task.setPlanEndDate(item.getEndDate());
                task.setUpdId(userId);
                task.setUpdDtm(now);
                measureTaskCommandPort.save(task);
        }
}
