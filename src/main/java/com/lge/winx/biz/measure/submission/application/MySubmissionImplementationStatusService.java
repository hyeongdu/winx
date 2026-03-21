package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionImplementationStatusUseCase;
import com.lge.winx.biz.measure.submission.application.port.PotentialStatusQueryUseCase;
import com.lge.winx.shared.AppClock;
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

    @Override
    public ImplementationStatusResponse getImplementationStatus(Long measureId) {
        // NodeMeasure 조회 (통화 코드)
        String currency = nodeMeasureQueryPort.findById(measureId)
                .map(NodeMeasure::getCurrencyCode)
                .orElse(null);

        // Task 목록 조회
        List<TaskExecutionItemResponse> tasks = taskExecutionQueryUseCase.getTasks(measureId);

        // Potential 현황 조회 (Plan, Act/FC, Previous Month, vs Plan, vs PM)
        List<PotentialStatusItemResponse> potentials = potentialStatusQueryUseCase.getPotentialStatus(measureId);

        return ImplementationStatusResponse.builder()
                .fetchedAt(AppClock.nowDateTime())
                .currency(currency)
                .tasks(tasks)
                .potentials(potentials)
                .build();
    }
}
