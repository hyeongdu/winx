package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApproverCommandUseCase;
import com.lge.winx.shared.res.BaseResDto;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 승인자 승인/반려 처리 (ApproverCommand)
 */
@RestController
@RequestMapping("/v2/measures/approvals/{approvalId}/approvers")
@RequiredArgsConstructor
@Hidden
public class MeasureApprovalApproverCommandController {

    private final MeasureApprovalApproverCommandUseCase measureApprovalApproverCommandUseCase;

    /**
     * 승인자 승인 처리
     */
    @PostMapping("/{approverId}/approve")
    public BaseResDto<Object> approve(
            @PathVariable Long approvalId,
            @PathVariable Long approverId
    ) {
        measureApprovalApproverCommandUseCase.approve(approvalId, approverId);
        return BaseResDto.success();
    }

    /**
     * 승인자 반려 처리
     */
    @PostMapping("/{approverId}/reject")
    public BaseResDto<Object> reject(
            @PathVariable Long approvalId,
            @PathVariable Long approverId
    ) {
        measureApprovalApproverCommandUseCase.reject(approvalId, approverId);
        return BaseResDto.success();
    }
}
