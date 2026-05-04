package com.lge.winx.biz.measure.submission.api;

import com.lge.winx.biz.measure.submission.api.dto.request.MySubmissionMeasureListRequest;
import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionImplementationStatusUseCase;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionMeasureListUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Measure Submission (제출)", description = "나의 Measure 리스트 현황 및 실행/수익화 조회 통합 관련 API")
@RestController
@RequestMapping("/v2/measure-submissions")
@RequiredArgsConstructor
@Validated
public class MySubmissionMeasureListController {

    private final MySubmissionMeasureListUseCase mySubmissionMeasureListUseCase;
    private final MySubmissionImplementationStatusUseCase mySubmissionImplementationStatusUseCase;

    @Operation(summary = "나의 Measure List (제출 현황) 조회", description = "접속한 사용자(Measure Owner)의 Measure 목록 및 제출 여부를 페이징으로 응답합니다. 각 항목에 보안 Measure 여부(isSecure)가 포함됩니다. search 파라미터로 MeasureId 또는 Measure명 검색 가능. 기본 정렬: trackingId 오름차순.")
    @GetMapping("/my-measures")
    public Page<MySubmissionMeasureItemResponse> getMySubmissionMeasures(
            @Valid @ModelAttribute MySubmissionMeasureListRequest request) {
        return mySubmissionMeasureListUseCase.getMySubmissionMeasures(request);
    }

    //TODO : submission Monitoring 에서 사용하는 API 로 Comment 전달 가능 여부 체크 필요
    @Operation(summary = "실행 현황 (Task 및 Potential) 조회", description = "특정 Measure의 실행 현황(Task) 및 수익화 현황(Potential)을 조회합니다.")
    @GetMapping("/{measureId}/implementation-status")
    public ImplementationStatusResponse getImplementationStatus(
            @PathVariable Long measureId) {
        return mySubmissionImplementationStatusUseCase.getImplementationStatus(measureId);
    }
}
