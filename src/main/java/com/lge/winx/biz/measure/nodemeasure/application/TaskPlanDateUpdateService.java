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
import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 노드 측정(IL2)에서 플랜으로부터 넘어온 Task 계획일 변경을 반영하고, 변경 이력(로그)을 남긴다.
 * 실제 insert/update는 {@link NodeMeasureTaskSnapshotUpdater}, 이력 저장은 {@link NodeMeasureTaskHistoryRecorder}가 담당한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskPlanDateUpdateService implements TaskPlanDateUpdateUseCase {

        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final NodeMeasureTaskSnapshotUpdater taskSnapshotUpdater;
        private final NodeMeasureTaskHistoryRecorder taskHistoryRecorder;

        /**
         * 측정 존재·IL2 여부를 검증한 뒤, 변경 맵이 비어 있지 않으면 Task 스냅샷을 갱신하고 히스토리를 기록한다.
         *
         * @param measureId 대상 노드 측정 ID
         * @param changes   플랜 측 식별자(맵 키) → 계획일 변경 DTO. null/empty면 아무것도 하지 않는다.
         */
        @Override
        public void updateTaskPlanDate(Long measureId, Map<Long, TaskPlanDateChangeDto> changes) {
                String userId = ContextInfoUtil.getContextMemberNoToString();
                log.info("updateTaskPlanDate(by changes) request: requesterId={}, measureId={}, count={}",
                                userId, measureId, changes != null ? changes.size() : 0);

                NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                                                "id: " + measureId));

                if (measure.getMeasureLevelCode().compareTo(MeasureLevelCode.IL2.getCode()) < 0) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                if (changes == null || changes.isEmpty()) {
                        return;
                }

                TaskUpdateSnapshotResult snapshots = taskSnapshotUpdater.updateTask(measureId, changes, userId, AppClock.nowDateTime());
                taskHistoryRecorder.recordHistory(snapshots, measure, userId, AppClock.nowDateTime());
        }
}
