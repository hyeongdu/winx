package com.lge.winx.biz.measure.measureLog.application;

import com.lge.winx.biz.measure.measureLog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTaskHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasureTaskHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComTaskChangeTypeCode;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskHistoryLogSaveService implements TaskHistoryLogSaveUseCase {

        private final MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;
        private final MeasureTaskHistoryCommandPort measureTaskHistoryCommandPort;
        private final MeasureTaskHistoryMapper measureTaskHistoryMapper;
        private final MeasureLogCommandPort measureLogCommandPort;

        @Override
        public void saveTaskHistoryAndLog(MeasureTask task, SaveTaskHistoryRequest request, NodeMeasure measure,
                        Integer diffEndDay, String requesterId, LocalDateTime now) {

                // 1. Version 채번
                int version = measureTaskHistoryQueryPort
                                .findMaxVersionByMeasureTaskId(task.getId())
                                .map(v -> v + 1)
                                .orElse(0);

                String changeTypeCode = (version == 0)
                                ? ComTaskChangeTypeCode.INITIAL_REGISTRATION.getCode()
                                : ComTaskChangeTypeCode.UPDATE.getCode();

                // 2. Command 조립 (isChanged 원본 비교 포함)
                MeasureTaskHistoryCreateCommand command = MeasureTaskHistoryCreateCommand.of(
                                task, request, version, diffEndDay, changeTypeCode, requesterId, now);

                // 3. 이력 저장
                MeasureTaskHistory savedHistory = measureTaskHistoryCommandPort
                                .save(measureTaskHistoryMapper.toEntity(command));

                // 4. 공통 로그 기록
                String logTypeCode = (version == 0)
                                ? ComMeasureLogTypeCode.TASK_CREATE.getCode()
                                : ComMeasureLogTypeCode.TASK_UPDATE.getCode();

                measureLogCommandPort.save(
                                measure.getId(),
                                measure.getMeasureLevelCode(),
                                ComMeasureLogTargetCode.TASK.getCode(),
                                logTypeCode,
                                savedHistory.getId());
        }

        @Override
        public void saveTaskDeletionHistoryAndLog(MeasureTask task, NodeMeasure measure,
                        String requesterId, LocalDateTime now) {

                // 1. Version 채번
                int version = measureTaskHistoryQueryPort
                                .findMaxVersionByMeasureTaskId(task.getId())
                                .map(v -> v + 1)
                                .orElse(0);

                // 2. Command 조립 - task의 마지막 상태 기록, changeTypeCode는 UPDATE
                SaveTaskHistoryRequest request = SaveTaskHistoryRequest.fromDeletion(task);
                MeasureTaskHistoryCreateCommand command = MeasureTaskHistoryCreateCommand.of(
                                task, request, version, null, ComTaskChangeTypeCode.UPDATE.getCode(), requesterId, now);

                // 3. 이력 저장
                MeasureTaskHistory savedHistory = measureTaskHistoryCommandPort
                                .save(measureTaskHistoryMapper.toEntity(command));

                // 4. 공통 로그 기록 - TASK_DELETE
                measureLogCommandPort.save(
                                measure.getId(),
                                measure.getMeasureLevelCode(),
                                ComMeasureLogTargetCode.TASK.getCode(),
                                ComMeasureLogTypeCode.TASK_DELETE.getCode(),
                                savedHistory.getId());
        }
}
