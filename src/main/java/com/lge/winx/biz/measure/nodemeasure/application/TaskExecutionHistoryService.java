package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.enums.ComTaskStatusCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskExecutionHistoryService implements TaskExecutionHistoryUseCase {

        private final MeasureTaskQueryPort measureTaskQueryPort;
        private final MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;

        @Override
        public Page<TaskHistoryItemResponse> getTaskHistory(Long nodeMeasureId, Pageable pageable) {
                List<Long> taskIds = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)
                                .stream()
                                .map(MeasureTask::getId)
                                .toList();

                return measureTaskHistoryQueryPort.findByMeasureTaskIds(taskIds, pageable)
                                .map(this::toResponse);
        }

        private TaskHistoryItemResponse toResponse(MeasureTaskHistory history) {
                return TaskHistoryItemResponse.builder()
                                .version(history.getVersion())
                                .trackingId(history.getTrackingId())
                                .action(history.getAction())
                                .remarks(history.getRemarks())
                                .taskStatus(toComCodeResponse(history.getTaskStatusCode()))
                                .planStartDate(history.getPlanStartDate())
                                .planEndDate(history.getPlanEndDate())
                                .actFcStartDate(history.getStartDate())
                                .actFcEndDate(history.getEndDate())
                                .modifiedAt(history.getRegDtm())
                                .modifiedBy(history.getRegId())
                                .build();
        }

        private ComCodeResponse toComCodeResponse(String code) {
                if (code == null) {
                        return null;
                }
                ComTaskStatusCode statusCode = ComTaskStatusCode.fromCode(code);
                return ComCodeResponse.builder()
                                .code(statusCode.getCode())
                                .name(statusCode.getName())
                                .build();
        }
}
