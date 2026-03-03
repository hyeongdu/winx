package com.lge.winx.biz.measure.submission.api;

import com.lge.winx.biz.measure.submission.api.dto.request.SubmitMeasureRequest;
import com.lge.winx.biz.measure.submission.application.port.MeasureSubmissionUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Measure Submission (제출) - Command", description = "Measure 제출 Command API")
@RestController
@RequestMapping("/api/v1/measure-submissions")
@RequiredArgsConstructor
public class MeasureSubmissionController {

    private final MeasureSubmissionUseCase measureSubmissionUseCase;

    @Operation(summary = "Act/FC Potential 제출", description = "Act/FC 데이터를 스냅샷으로 저장합니다. referenceUpdatedAt 일치 여부로 stale 여부를 검증합니다.")
    @PostMapping("/{measureId}/submit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void submit(
            @PathVariable Long measureId,
            @RequestBody SubmitMeasureRequest request) {
        measureSubmissionUseCase.submit(measureId, request);
    }
}
