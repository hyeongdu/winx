package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.ApprovalListItemResponse;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalExportUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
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
@Tag(name = "V2 Measure Approval Query", description = "승인 목록 조회 API (필터·페이징, 요청취소 제외·타인 승인취소(04) 제외·본인 승인취소 건 포함, 멀티셀렉트)")
public class MeasureApprovalApprovalQueryController {

    private final MeasureApprovalApprovalQueryUseCase measureApprovalApprovalQueryUseCase;
    private final MeasureApprovalApprovalExportUseCase measureApprovalApprovalExportUseCase;

    @Operation(summary = "전체 승인 요청 목록 조회", description = "비즈니스 소속 검증 후, PMO/Admin이면 해당 비즈니스 전체, 아니면 본인 소속 measure만 조회. 필터·페이징·멀티셀렉트. 요청취소(02) 제외, 승인취소(04)는 본인이 승인취소한 건만 포함·그 외 04 제외. 레벨 상향은 IL0→IL1, IL1→IL2, IL2→IL3, IL3→IL4 경로만 조회하며, IL2는 Controller→Module Leader→PMO 순차, IL3는 Controller→Module Leader 순차, IL1·IL4는 단일 승인. 응답에 businessId, requestId, approvalId, measureTrackingId, 승인자/owner 이름·직급·부서, 승인/요청 코멘트 포함.", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping
    public BaseResDto<Page<ApprovalListItemResponse>> getAllApprovals(
            @ParameterObject ApprovalListRequest request,
            @ParameterObject @PageableDefault(size = 20, sort = "requestDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<ApprovalListItemDto> result = measureApprovalApprovalQueryUseCase.getAllApprovals(request, pageable);
        Page<ApprovalListItemResponse> response = result.map(ApprovalListItemResponse::from);
        return BaseResDto.success(response);
    }

    @Operation(summary = "승인 요청 목록 전체 조회 (엑셀용)", description = "동일 필터·동일 승인취소(04) 포함 규칙 적용, 페이징 없이 전체 목록 JSON 반환. 클라이언트에서 JSON → 엑셀 변환.", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/excel")
    public BaseResDto<List<ApprovalListItemResponse>> getAllApprovalsForExcel(
            @ParameterObject ApprovalListRequest request
    ) {
        List<ApprovalListItemDto> list = measureApprovalApprovalExportUseCase.getAllApprovalsForExport(request);
        List<ApprovalListItemResponse> response = list.stream().map(ApprovalListItemResponse::from).toList();
        return BaseResDto.success(response);
    }
}
