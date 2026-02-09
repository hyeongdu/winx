package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.RequestCancelRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropRequestCancelUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpRequestCancelUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferRequestCancelUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 승인 요청 취소 API.
 * drop / 권한이관 / level-up 별로 분리. 0번째 승인자(approval_order=1)가 REQUEST 상태일 때만 취소 가능.
 */
@RestController
@RequestMapping("/v2/measures/approvals/request-cancel")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Approval Request Cancel", description = "승인 요청 취소 API (drop, 권한이관, 레벨상향)")
public class MeasureApprovalRequestCancelCommandController {

    private final MeasureApprovalDropRequestCancelUseCase dropRequestCancelUseCase;
    private final MeasureApprovalOwnerTransferRequestCancelUseCase ownerTransferRequestCancelUseCase;
    private final MeasureApprovalLevelUpRequestCancelUseCase levelUpRequestCancelUseCase;

    @Operation(summary = "DROP 승인 요청 취소", description = "0번째 승인자가 REQUEST 상태일 때만 가능. approvalId, comment 필수.")
    @PostMapping("/drop")
    public BaseResDto<Boolean> cancelDropRequest(@RequestBody @Valid RequestCancelRequest request) {
        dropRequestCancelUseCase.execute(request);
        return BaseResDto.success(true);
    }

    @Operation(summary = "권한이관 승인 요청 취소", description = "0번째 승인자가 REQUEST 상태일 때만 가능. approvalId, comment 필수.")
    @PostMapping("/owner-transfer")
    public BaseResDto<Boolean> cancelOwnerTransferRequest(@RequestBody @Valid RequestCancelRequest request) {
        ownerTransferRequestCancelUseCase.execute(request);
        return BaseResDto.success(true);
    }

    @Operation(summary = "레벨상향 승인 요청 취소", description = "0번째 승인자가 REQUEST 상태일 때만 가능. approvalId, comment 필수.")
    @PostMapping("/level-up")
    public BaseResDto<Boolean> cancelLevelUpRequest(@RequestBody @Valid RequestCancelRequest request) {
        levelUpRequestCancelUseCase.execute(request);
        return BaseResDto.success(true);
    }
}
