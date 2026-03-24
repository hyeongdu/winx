package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionExcelResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Submission Monitoring", description = "Submission Monitoring 조회 API")
@RestController
@RequestMapping("/v2/dashboard/submission-monitoring")
@RequiredArgsConstructor
@Validated
public class SubmissionMonitoringQueryController {

    private final SubmissionMonitoringQueryUseCase submissionMonitoringQueryUseCase;

    @GetMapping("/modules/summary")
    @Operation(
            summary = "Submission Monitoring 모듈별 제출 요약 조회",
            description = "상단 모듈 카드 전용 API입니다. 이번 달 기준 제출 현황만 집계하고, 목록 필터/페이지와 무관합니다. "
                    + "집계 대상은 node_measure.node_business_id=businessId, measure_level_code in (02,03,04), "
                    + "measure_status_code=START(00), is_active=true 조건을 모두 만족하는 Measure입니다. "
                    + "제출 여부는 measure_submission(year, month) 존재 여부로 판단합니다. "
                    + "submissionRate는 (submittedCount / requiredSubmissionCount) * 100이며, 소수 1자리 HALF_UP 반올림을 적용합니다. "
                    + "requiredSubmissionCount가 0이면 0.0으로 반환합니다. "
                    + "정렬 파라미터는 지원하지 않으며 서버 기본 정렬은 submissionRate 내림차순 후 moduleId 오름차순입니다. "
                    + "카드 순서 변경은 FE에서 처리합니다.")
    public SubmissionMonitoringModuleSummaryResponse getModuleSummary(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull
            @RequestParam Long businessId) {
        return submissionMonitoringQueryUseCase.getModuleSummary(businessId);
    }

    @GetMapping("/submissions")
    @Operation(
            summary = "Submission Monitoring 목록 조회",
            description = "하단 Monthly Submission 현황 조회 API입니다. "
                    + "대상 Measure는 summary와 동일하게 IL2~IL4 + START + is_active=true + business scope 조건을 사용합니다. "
                    + "submissionStatus 코드는 SUBMITTED(제출 완료), NOT_SUBMITTED(미제출) 입니다. "
                    + "상태 판정은 이번 달 제출 존재 시 SUBMITTED, 미제출이면 NOT_SUBMITTED 입니다. "
                    + "mailReminderAvailable은 메일 독촉 발송 가능 여부를 마감일시 기준으로 응답합니다. "
                    + "keyword가 null이거나 trim 후 blank이면 검색 조건은 적용하지 않습니다. "
                    + "정렬은 Pageable sort로 복수 정렬을 지원하며, 허용 필드는 "
                    + "trackingId, moduleName, workstreamName, measureName, departmentName, measureOwnerName, currentIl, ilApprovedDate, submissionStatus, submissionDate, lastUpdateDate, isApprovalInProgress 입니다. "
                    + "모든 정렬은 마지막 tie-breaker로 nodeMeasureId 오름차순을 강제 적용합니다. "
                    + "기본 정렬은 trackingId 오름차순입니다.")
    public SubmissionMonitoringSubmissionPageResponse getSubmissions(
            @Valid @ParameterObject SubmissionMonitoringSubmissionRequest query,
            @ParameterObject
            @PageableDefault(size = 20, sort = "trackingId", direction = Sort.Direction.ASC) Pageable pageable,
            @Parameter(description = "언어 (ko/en)", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        return submissionMonitoringQueryUseCase.getSubmissions(query, pageable, lang);
    }

    @GetMapping("/submissions/excel")
    @Operation(
            summary = "Submission Monitoring 엑셀 다운로드용 목록 조회",
            description = "엑셀 다운로드를 위한 전체 목록 조회 API입니다. "
                    + "필터 조건과 상태 판정, 정렬 규칙은 /submissions와 동일하고 페이지는 적용하지 않습니다. "
                    + "정렬은 Pageable sort로 복수 정렬을 지원하며, 허용 필드는 "
                    + "trackingId, moduleName, workstreamName, measureName, departmentName, measureOwnerName, currentIl, ilApprovedDate, submissionStatus, submissionDate, lastUpdateDate, isApprovalInProgress 입니다. "
                    + "모든 정렬은 마지막 tie-breaker로 nodeMeasureId 오름차순을 강제 적용합니다. "
                    + "기본 정렬은 trackingId 오름차순입니다.")
    public SubmissionMonitoringSubmissionExcelResponse getSubmissionsExcel(
            @Valid @ParameterObject SubmissionMonitoringSubmissionRequest query,
            @ParameterObject
            @PageableDefault(sort = "trackingId", direction = Sort.Direction.ASC) Pageable pageable,
            @Parameter(description = "언어 (ko/en)", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        return submissionMonitoringQueryUseCase.getSubmissionsExcel(query, pageable, lang);
    }
}
