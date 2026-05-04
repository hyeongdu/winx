package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionImplementationStatusUseCase;
import com.lge.winx.biz.measure.submission.application.port.PotentialStatusQueryUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MySubmissionImplementationStatusService implements MySubmissionImplementationStatusUseCase {

    private final TaskExecutionQueryUseCase taskExecutionQueryUseCase;
    private final PotentialStatusQueryUseCase potentialStatusQueryUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureSubmissionQueryPort measureSubmissionQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public ImplementationStatusResponse getImplementationStatus(Long measureId) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort
                .findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + measureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                nodeMeasure.getNodeBusinessId(), nodeMeasure.getId());

        String currency = nodeMeasure.getCurrencyCode();

        // 이번 달 제출 코멘트 조회
        LocalDate today = AppClock.today();
        String comment = measureSubmissionQueryPort
                .findByNodeMeasureIdAndYearAndMonth(measureId, today.getYear(), today.getMonthValue())
                .map(MeasureSubmission::getComment)
                .orElse(null);

        // Task 목록 조회
        TaskExecutionSectionResponse tasks = taskExecutionQueryUseCase.getTasks(measureId);

        // Potential 현황 조회 (Plan, Act/FC, Previous Month, vs Plan, vs PM)
        List<PotentialStatusItemResponse> potentials = potentialStatusQueryUseCase.getPotentialStatus(measureId);

        return ImplementationStatusResponse.builder()
                .fetchedAt(AppClock.nowDateTime())
                .comment(comment)
                .currency(currency)
                .tasks(tasks.getTasks())
                .potentials(potentials)
                .build();
    }
}
