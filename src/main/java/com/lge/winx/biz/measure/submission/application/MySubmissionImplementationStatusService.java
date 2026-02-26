package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionImplementationStatusUseCase;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MySubmissionImplementationStatusService implements MySubmissionImplementationStatusUseCase {

    private final TaskExecutionQueryUseCase taskExecutionQueryUseCase;

    @Override
    public ImplementationStatusResponse getImplementationStatus(Long measureId) {
        // Task 목록 조회 (기존 로직 100% 재사용)
        List<TaskExecutionItemResponse> tasks = taskExecutionQueryUseCase.getTasks(measureId);

        // Potential 부분은 아직 빈 리스트로 반환 (추후 구현)
        return ImplementationStatusResponse.builder()
//                .tasks(tasks)
                .potentials(List.of())
                .build();
    }
}
