package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropApproveUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropRejectUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpRejectUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferApproveUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferRejectUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/v2/measures/approvals")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Approval Approver", description = "승인(drop, 권한이관, 레벨상향) 승인/반려/승인취소 API")
public class MeasureApprovalApproverCommandController {

    private final MeasureApprovalDropApproveUseCase dropApproveUseCase;
    private final MeasureApprovalDropRejectUseCase dropRejectUseCase;
    private final MeasureApprovalOwnerTransferApproveUseCase ownerTransferApproveUseCase;
    private final MeasureApprovalOwnerTransferRejectUseCase ownerTransferRejectUseCase;
    private final MeasureApprovalLevelUpApproveUseCase levelUpApproveUseCase;
    private final MeasureApprovalLevelUpRejectUseCase levelUpRejectUseCase;

    @Operation(summary = "DROP 승인 일괄 처리")
    @PostMapping("/drop/approve")
    @Hidden
    public BaseResDto<Object> approveDrop(@RequestBody @Valid ApproverCommandRequest request) {
        dropApproveUseCase.execute(request);
        return BaseResDto.success();
    }

    @Operation(summary = "DROP 반려 일괄 처리")
    @PostMapping("/drop/reject")
    @Hidden
    public BaseResDto<Object> rejectDrop(@RequestBody @Valid ApproverCommandRequest request) {
        dropRejectUseCase.execute(request);
        return BaseResDto.success();
    }

    @Operation(summary = "권한이관 승인 일괄 처리")
    @PostMapping("/owner-transfer/approve")
    @Hidden
    public BaseResDto<Object> approveOwnerTransfer(@RequestBody @Valid ApproverCommandRequest request) {
        ownerTransferApproveUseCase.execute(request);
        return BaseResDto.success();
    }

    @Operation(summary = "권한이관 반려 일괄 처리")
    @PostMapping("/owner-transfer/reject")
    @Hidden
    public BaseResDto<Object> rejectOwnerTransfer(@RequestBody @Valid ApproverCommandRequest request) {
        ownerTransferRejectUseCase.execute(request);
        return BaseResDto.success();
    }

    @Operation(summary = "레벨상향 승인 일괄 처리 (레벨별 분기는 백엔드에서 처리)")
    @PostMapping("/level-up/approve")
    public BaseResDto<Boolean> approveLevelUp(@RequestBody @Valid ApproverCommandRequest request) {
        levelUpApproveUseCase.execute(request);
        return BaseResDto.success(true);
    }

    @Operation(summary = "레벨상향 반려 일괄 처리")
    @PostMapping("/level-up/reject")
    @Hidden
    public BaseResDto<Object> rejectLevelUp(@RequestBody @Valid ApproverCommandRequest request) {
        levelUpRejectUseCase.execute(request);
        return BaseResDto.success();
    }
}
