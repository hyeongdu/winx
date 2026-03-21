package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Mass Upload — Task 시트 적용. IL1은 Plan 일자만, IL2+는 Act/FC 포함.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadTaskApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final TaskExecutionSaveUseCase taskExecutionSaveUseCase;

    public void applyTaskRows(Long nodeBusinessId, String trackingId, String measureLevelCode, MeasureTaskPotentialDto dto) {
        if (dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return;
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        Long nodeMeasureId = measureOpt.get().getId();
        boolean il1OnlyPlan = MeasureLevelCode.IL1.getCode().equals(measureLevelCode);

        List<SaveTaskExecutionItemRequest> items = new ArrayList<>();
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            Integer taskTrackingId = MassUploadApplyCellSupport.parseInteger(
                    MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.TASK_TRACKING_ID));
            if (taskTrackingId == null) {
                continue;
            }
            Optional<MeasureTask> existing = measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, taskTrackingId);
            SaveTaskExecutionItemRequest item = new SaveTaskExecutionItemRequest();
            item.setId(existing.map(MeasureTask::getId).orElse(null));
            item.setAction(MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.ACTION));
            item.setRemarks(MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.REMARKS));
            item.setTaskStatusCode(ComTaskStatusCode.STARTED.getCode());
            if (il1OnlyPlan) {
                item.setActFcStartDate(MassUploadApplyCellSupport.parseLocalDate(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_START)));
                item.setActFcEndDate(MassUploadApplyCellSupport.parseLocalDate(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_END)));
            } else {
                item.setActFcStartDate(MassUploadApplyCellSupport.parseLocalDate(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.START)));
                item.setActFcEndDate(MassUploadApplyCellSupport.parseLocalDate(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.END)));
                if (item.getActFcStartDate() == null) {
                    item.setActFcStartDate(MassUploadApplyCellSupport.parseLocalDate(
                            MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_START)));
                }
                if (item.getActFcEndDate() == null) {
                    item.setActFcEndDate(MassUploadApplyCellSupport.parseLocalDate(
                            MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_END)));
                }
            }
            items.add(item);
        }
        if (items.isEmpty()) {
            return;
        }
        SaveTaskExecutionRequest request = new SaveTaskExecutionRequest();
        request.setNodeMeasureId(nodeMeasureId);
        request.setTasks(items);
        log.info("[MassUpload] saving tasks | trackingId={} nodeMeasureId={} taskCount={}", trackingId, nodeMeasureId, items.size());
        taskExecutionSaveUseCase.saveTasks(request);
        log.debug("[MassUpload] tasks saved trackingId={} count={}", trackingId, items.size());
    }
}
