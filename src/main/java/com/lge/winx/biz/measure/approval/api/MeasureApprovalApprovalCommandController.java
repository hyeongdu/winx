package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalCommandUseCase;
import com.lge.winx.shared.res.BaseResDto;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 전체 승인 요청 조회 (ApprovalCommand - 조회)
 */
@RestController
@RequestMapping("/v2/measures/approvals")
@RequiredArgsConstructor
@Hidden
public class MeasureApprovalApprovalCommandController {

    private final MeasureApprovalApprovalCommandUseCase measureApprovalApprovalCommandUseCase;

    /**
     * 전체 승인 요청 목록 조회 (모든 승인요청-승인상태)
     */
    @GetMapping
    public BaseResDto<Object> getAllApprovals(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return BaseResDto.success(measureApprovalApprovalCommandUseCase.getAllApprovals(page, size));
    }
}
