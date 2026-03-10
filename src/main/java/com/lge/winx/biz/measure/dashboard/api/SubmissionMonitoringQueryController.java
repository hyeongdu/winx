package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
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

@Tag(name = "V2 Submission Monitoring", description = "Submission Monitoring 議고쉶 API")
@RestController
@RequestMapping("/v2/dashboard/submission-monitoring")
@RequiredArgsConstructor
@Validated
public class SubmissionMonitoringQueryController {

    private final SubmissionMonitoringQueryUseCase submissionMonitoringQueryUseCase;

    @GetMapping("/modules/summary")
    @Operation(
            summary = "Submission Monitoring 紐⑤뱢蹂??쒖텧 ?붿빟 議고쉶",
            description = "?곷떒 移대뱶 ?꾩슜 API?낅땲?? ?대쾲 ??湲곗? ?쒖텧 ?꾪솴留?吏묎퀎?섎ŉ, 紐⑸줉 ?꾪꽣/?섏씠吏뺢낵 臾닿??⑸땲?? "
                    + "吏묎퀎 ??곸? node_measure.node_business_id=businessId, measure_level_code in (02,03,04), "
                    + "measure_status_code=START(00), is_active=true 議곌굔??紐⑤몢 留뚯”?섎뒗 Measure?낅땲?? "
                    + "?쒖텧 ?щ???measure_submission(year, month) 議댁옱 ?щ?濡??먮떒?⑸땲?? "
                    + "submissionRate 怨꾩궛?앹? (submittedCount / requiredSubmissionCount) * 100 ?대ŉ, "
                    + "?뚯닔 1?먮━ HALF_UP 諛섏삱由쇱쓣 ?곸슜?⑸땲?? requiredSubmissionCount媛 0?대㈃ 0.0?쇰줈 諛섑솚?⑸땲?? "
                    + "?뺣젹 ?뚮씪誘명꽣??吏?먰븯吏 ?딆쑝硫??쒕쾭 湲곕낯 ?뺣젹? submissionRate ?대┝李⑥닚, ?숇쪧 ??moduleId ?ㅻ쫫李⑥닚?낅땲?? "
                    + "移대뱶 ?쒖꽌 蹂寃쎌? FE?먯꽌 ?ъ젙?ы빀?덈떎.")
    public SubmissionMonitoringModuleSummaryResponse getModuleSummary(
            @Parameter(description = "?ъ뾽 ID", example = "1")
            @NotNull
            @RequestParam Long businessId) {
        return submissionMonitoringQueryUseCase.getModuleSummary(businessId);
    }

    @GetMapping("/submissions")
    @Operation(
            summary = "Submission Monitoring 목록 조회",
            description = "하단 Monthly Submission 현황 조회 API입니다. "
                    + "대상 Measure는 summary와 동일하게 IL2~IL4 + START + is_active=true + business scope 조건을 사용합니다. "
                    + "submissionStatus 코드는 SUBMITTED(제출 완료), PENDING(제출 대기), NOT_SUBMITTED(미제출) 입니다. "
                    + "상태 판정 우선순위는 이번 달 제출 존재 시 SUBMITTED, 미제출이면서 마감 전이면 PENDING, 미제출이면서 마감 후면 NOT_SUBMITTED 입니다. "
                    + "마감은 deadline_setting에서 is_active=true 중 reg_dtm 최신 1건(day,time)을 사용하며, 마감 설정이 없으면 미제출 건도 모두 PENDING으로 간주합니다. "
                    + "keyword가 null이거나 trim 후 blank이면 검색 조건은 적용하지 않습니다. "
                    + "정렬은 Pageable sort로 복수 정렬을 지원하며, 허용 필드는 "
                    + "trackingId, moduleName, workstreamName, measureName, departmentName, measureOwnerName, currentIl, ilApprovedDate, submissionStatus, submissionDate, lastUpdateDate, isApprovalInProgress 입니다. "
                    + "모든 정렬의 마지막 tie-breaker는 nodeMeasureId 오름차순이 강제 적용됩니다. "
                    + "기본 정렬은 trackingId 오름차순입니다.")
    public SubmissionMonitoringSubmissionPageResponse getSubmissions(
            @Valid @ParameterObject SubmissionMonitoringSubmissionRequest query,
            @ParameterObject
            @PageableDefault(size = 20, sort = "trackingId", direction = Sort.Direction.ASC) Pageable pageable) {
        return submissionMonitoringQueryUseCase.getSubmissions(query, pageable);
    }
}