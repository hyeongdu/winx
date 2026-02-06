package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropApproveUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** DROP 승인 UseCase 구현 — 공통 로직은 {@link MeasureApprovalApproverCommandService}에 위임. */
@Service
@RequiredArgsConstructor
public class MeasureApprovalDropApproveCommandService implements MeasureApprovalDropApproveUseCase {

    private final MeasureApprovalApproverCommandService approverCommandService;

    @Override
    public void execute(ApproverCommandRequest request) {
        approverCommandService.approveDrop(request);
    }
}
