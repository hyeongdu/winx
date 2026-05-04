package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.MeasureTaskTrackingPolicy;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.common.enums.ComTaskStatusCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskExecutionQueryService implements TaskExecutionQueryUseCase {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public TaskExecutionSectionResponse getTasks(Long nodeMeasureId) {
        NodeMeasure measure = nodeMeasureQueryPort
                .findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        List<TaskExecutionItemResponse> tasks = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(this::toResponse)
                .toList();
        int nextTrackingId = MeasureTaskTrackingPolicy.nextTrackingId(
                measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId));
        return TaskExecutionSectionResponse.builder()
                .tasks(tasks)
                .nextTrackingId(nextTrackingId)
                .build();
    }

    private TaskExecutionItemResponse toResponse(MeasureTask task) {
        return TaskExecutionItemResponse.builder()
                .id(task.getId())
                .trackingId(task.getTrackingId())
                .action(task.getAction())
                .remarks(task.getRemarks())
                .taskStatus(toComCodeResponse(task.getTaskStatusCode()))
                .planStartDate(task.getPlanStartDate())
                .planEndDate(task.getPlanEndDate())
                .actFcStartDate(task.getStartDate())
                .actFcEndDate(task.getEndDate())
                .diffEndDay(task.getDiffEndDay())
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
