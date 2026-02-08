package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropApproveUseCase;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** DROP 승인 UseCase 구현 — 공통 로직은 {@link MeasureApprovalApproverCommandService}에 위임. */
@Service
@RequiredArgsConstructor
public class MeasureApprovalDropApproveCommandService implements MeasureApprovalDropApproveUseCase {

    private final MeasureApprovalApproverCommandService approverCommandService;

    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        return approverCommandService.approveDrop(request);
    }
}
