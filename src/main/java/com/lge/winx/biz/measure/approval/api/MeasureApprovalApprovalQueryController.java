package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.ApprovalListItemResponse;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalQueryUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalCountForApproverUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

/**
 * 전체 승인 요청 조회 API (Approval Query).
 * <ul>
 *   <li>요청 파라미터: 비즈니스 ID(businessId) 필수, 나머지 필터·페이징·정렬은 선택.</li>
 *   <li>요청취소(approval_status_code=02) 건은 조회 결과에서 제외.</li>
 *   <li>사업 소속 검증 후, PMO/Admin이면 해당 사업 전체 승인 건, 아니면 본인이 속한 Measure만 조회.</li>
 *   <li>응답: 메저 ID·trackingId·명, 승인/승인자 테이블 일련번호, 요청/승인자 코멘트, 요청 레벨, Owner/승인자 이름·직급·부서, 요청일·승인일 등.</li>
 *   <li>year(선택): 해당 연도가 measure의 startYear~endYear 구간에 포함되면 해당 measure의 승인 건만 조회.</li>
 * </ul>
 */
@RestController
@RequestMapping("/v2/measures/approvals/list")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Approval Query", description = "승인 목록 조회 API (필터·페이징, 요청취소 제외, 멀티셀렉트 가능하도록 적용용)")
public class MeasureApprovalApprovalQueryController {

    private final MeasureApprovalApprovalQueryUseCase measureApprovalApprovalQueryUseCase;

    @Operation(summary = "전체 승인 요청 목록 조회", description = "비즈니스 소속 검증 후, PMO/Admin이면 해당 비즈니스 전체, 아니면 본인 소속 measure만 조회. 필터·페이징·멀티셀렉트. 요청취소(02) 제외. 응답에 businessId, requestId, approvalId, measureTrackingId, 승인자/owner 이름·직급·부서, 승인/요청 코멘트 포함.")
    @GetMapping
    public BaseResDto<Page<ApprovalListItemResponse>> getAllApprovals(
            @Parameter(description = "비즈니스 ID (필수). context user가 속한 비즈니스만 허용", required = true) @RequestParam Long businessId,
            @ParameterObject @PageableDefault(size = 20, sort = "requestDate", direction = Sort.Direction.DESC) Pageable pageable,
            @Parameter(description = "Measure ID 목록 (node_measure.id). 복수 선택 가능") @RequestParam(required = false) List<Long> measureIds,
            @Parameter(description = "Measure Owner ID 목록. 복수 선택 가능") @RequestParam(required = false) List<Long> measureOwnerIds,
            @Parameter(description = "승인자 ID 목록 (현재 차례 승인자 member_no). 복수 선택 가능") @RequestParam(required = false) List<Long> approverIds,
            @Parameter(description = "요청구분코드 목록 (00:레벨상향, 01:DROP, 02:권한이관). 복수 선택 가능", example = "00") @RequestParam(required = false) List<String> approvalTypeCodes,
            @Parameter(description = "승인상태 목록 (00:요청, 01:승인, 03:재검토, 04:승인취소). 요청취소(02)는 조회 제외. 복수 선택 가능", schema = @Schema(type = "array", implementation = String.class, example = "[\"00\", \"01\"]")) @RequestParam(required = false) List<String> approvalStatusCodes,
            @Parameter(description = "레벨 정보 목록 (measure_level.code, 예: 01=IL1). 복수 선택 가능", example = "01") @RequestParam(required = false) List<String> measureLevelCodes,
            @Parameter(description = "연도 (선택). 해당 연도를 보유한 measure(startYear~endYear 구간 포함)의 승인 건만 조회", example = "2024") @RequestParam(required = false) Integer year
    ) {
        ApprovalListRequest request = new ApprovalListRequest();
        request.setBusinessId(businessId);
        request.setMeasureIds(measureIds);
        request.setMeasureOwnerIds(measureOwnerIds);
        request.setApproverIds(approverIds);
        request.setApprovalTypeCodes(approvalTypeCodes);
        request.setApprovalStatusCodes(approvalStatusCodes);
        request.setMeasureLevelCodes(measureLevelCodes);
        request.setYear(year);

        Page<ApprovalListItemDto> result = measureApprovalApprovalQueryUseCase.getAllApprovals(request, pageable);
        Page<ApprovalListItemResponse> response = result.map(ApprovalListItemResponse::from);
        return BaseResDto.success(response);
    }


}
