package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.common.enums.ComTaskStatusCode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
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
        private final UserQueryPort userQueryPort;
        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

        @Override
        public Page<TaskHistoryItemResponse> getTaskHistory(Long nodeMeasureId, Pageable pageable) {
                NodeMeasure measure = nodeMeasureQueryPort
                                .findById(nodeMeasureId)
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
                measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                                measure.getNodeBusinessId(), measure.getId());

                List<Long> taskIds = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)
                                .stream()
                                .map(MeasureTask::getId)
                                .toList();

                if (taskIds.isEmpty()) {
                        return Page.empty(pageable);
                }

                // Potential 이력과 달리 Task는 버전당 전체 스냅샷이 아니라 is_changed=true 인 행만 노출
                Page<MeasureTaskHistory> historyPage =
                                measureTaskHistoryQueryPort.findChangedByMeasureTaskIds(taskIds, pageable);

                Set<Long> userIds = historyPage.getContent().stream()
                                .map(MeasureTaskHistory::getRegId)
                                .filter(Objects::nonNull)
                                .map(this::parseUserId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toSet());

                Map<Long, String> userMap = userQueryPort.findAllById(userIds).stream()
                                .collect(Collectors.toMap(User::getId,
                                                user -> user.getName() != null ? user.getName() : String.valueOf(user.getId()),
                                                (u1, u2) -> u1));

                return historyPage.map(history -> toResponse(history, userMap));
        }

        private TaskHistoryItemResponse toResponse(MeasureTaskHistory history, Map<Long, String> userMap) {
                String modifiedBy = history.getRegId();
                if (modifiedBy != null) {
                        Long userId = parseUserId(modifiedBy);
                        if (userId != null && userMap.containsKey(userId)) {
                                modifiedBy = userMap.get(userId);
                        }
                }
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
                                .modifiedBy(modifiedBy)
                                .build();
        }

        private Long parseUserId(String regId) {
                try {
                        return Long.valueOf(regId);
                } catch (NumberFormatException e) {
                        return null;
                }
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
