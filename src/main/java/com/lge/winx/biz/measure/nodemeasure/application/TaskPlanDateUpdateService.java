package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskSnapshotUpdater;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskPlanDateUpdateUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskPlanDateUpdateService implements TaskPlanDateUpdateUseCase {

        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final NodeMeasureTaskSnapshotUpdater taskSnapshotUpdater;
        private final NodeMeasureTaskHistoryRecorder taskHistoryRecorder;

        @Override
        public void updateTaskPlanDate(Long measureId, Map<Long, TaskPlanDateChangeDto> changes) {
                String userId = ContextInfoUtil.getContextMemberNoToString();
                log.info("updateTaskPlanDate(by changes) request: requesterId={}, measureId={}, count={}",
                                userId, measureId, changes != null ? changes.size() : 0);

                NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                                                "id: " + measureId));

                if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                if (changes == null || changes.isEmpty()) {
                        return;
                }

                LocalDateTime now = AppClock.nowDateTime();
                TaskUpdateSnapshotResult snapshots = taskSnapshotUpdater.updateTask(measureId, changes, userId, now);
                taskHistoryRecorder.recordHistory(snapshots, measure, userId, now);
        }
}
