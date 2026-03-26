package com.lge.winx.biz.measure.measurelog.application;

import com.lge.winx.biz.measure.measurelog.application.component.MeasureHistoryVersionResolver;
import com.lge.winx.biz.measure.measurelog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.measurelog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTaskHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasureTaskHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryCommandPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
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

        private final MeasureHistoryVersionResolver measureHistoryVersionResolver;
        private final MeasureTaskHistoryCommandPort measureTaskHistoryCommandPort;
        private final MeasureTaskHistoryMapper measureTaskHistoryMapper;
        private final MeasureLogCommandPort measureLogCommandPort;

        @Override
        public void saveTaskHistoryAndLog(MeasureTask task, SaveTaskHistoryRequest request, NodeMeasure measure,
                        Integer diffEndDay, String requesterId, LocalDateTime now) {
                saveTaskHistoryAndLog(task, request, measure, diffEndDay, requesterId, now, null);
        }

        @Override
        public void saveTaskHistoryAndLog(MeasureTask task, SaveTaskHistoryRequest request, NodeMeasure measure,
                        Integer diffEndDay, String requesterId, LocalDateTime now, Integer fixedVersion) {
                // 1. Version 채번 (fixedVersion이 있으면 해당 버전 고정 사용)
                int version = fixedVersion != null
                                ? fixedVersion
                                : measureHistoryVersionResolver.nextTaskVersion(measure.getId());

                // 2. Command 조립 (isChanged 원본 비교 포함)
                MeasureTaskHistoryCreateCommand command = MeasureTaskHistoryCreateCommand.of(
                                task, request, version, diffEndDay, requesterId, now);
                // TODO: remove legacy task_change_type_code dependent flow completely.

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
                                savedHistory.getId(),
                                version);
        }

}
