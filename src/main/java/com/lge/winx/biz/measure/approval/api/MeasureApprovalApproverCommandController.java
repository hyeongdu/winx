package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropApproveUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropRejectUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveCancelUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpRejectUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferApproveUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferRejectUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 승인자 승인/반려 처리 (ApproverCommand)
 * — drop / 권한이관 / level-up 별 API 분리, 요청 ID 여러 개 일괄 처리
 */
@RestController
@RequestMapping("/v2/measures/approvals/approver")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Approval Approver", description = "승인(drop, 권한이관, 레벨상향) 승인/반려/승인취소 API")
public class MeasureApprovalApproverCommandController {

    private final MeasureApprovalDropApproveUseCase dropApproveUseCase;
    private final MeasureApprovalDropRejectUseCase dropRejectUseCase;
    private final MeasureApprovalOwnerTransferApproveUseCase ownerTransferApproveUseCase;
    private final MeasureApprovalOwnerTransferRejectUseCase ownerTransferRejectUseCase;
    private final MeasureApprovalLevelUpApproveUseCase levelUpApproveUseCase;
    private final MeasureApprovalLevelUpRejectUseCase levelUpRejectUseCase;
    private final MeasureApprovalLevelUpApproveCancelUseCase levelUpApproveCancelUseCase;

    @Operation(summary = "DROP 승인 일괄 처리", description = "검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/drop/approve")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> approveDrop(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = dropApproveUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }

    @Operation(summary = "DROP 반려 일괄 처리", description = "검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/drop/reject")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> rejectDrop(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = dropRejectUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }

    @Operation(summary = "권한이관 승인 일괄 처리", description = "검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/owner-transfer/approve")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> approveOwnerTransfer(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = ownerTransferApproveUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }

    @Operation(summary = "권한이관 반려 일괄 처리", description = "검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/owner-transfer/reject")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> rejectOwnerTransfer(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = ownerTransferRejectUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }

    @Operation(summary = "레벨상향 승인 일괄 처리 (레벨별 분기는 백엔드에서 처리)", description = "검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/level-up/approve")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> approveLevelUp(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = levelUpApproveUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }

    @Operation(summary = "레벨상향 반려 일괄 처리", description = "검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/level-up/reject")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> rejectLevelUp(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = levelUpRejectUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }

    @Operation(summary = "레벨상향 승인 취소 처리", description = "순차 승인에서만 가능(IL1 -> IL2) . 검증 실패 건의 approvalId/nodeMeasureId/trackingId 리스트를 data로 반환")
    @PostMapping("/level-up/approve-cancel")
    public BaseResDto<List<ApproverCommandValidationErrorResponse>> cancelLevelUpApproval(@RequestBody @Valid ApproverCommandRequest request) {
        List<ApproverCommandValidationErrorResponse> validationErrors = levelUpApproveCancelUseCase.execute(request);
        return BaseResDto.success(validationErrors);
    }
}
