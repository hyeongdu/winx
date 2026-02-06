package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropRejectUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** DROP 반려 UseCase 구현 — 공통 로직은 {@link MeasureApprovalApproverCommandService}에 위임. */
@Service
@RequiredArgsConstructor
public class MeasureApprovalDropRejectCommandService implements MeasureApprovalDropRejectUseCase {

    private final MeasureApprovalApproverCommandService approverCommandService;

    @Override
    public void execute(ApproverCommandRequest request) {
        approverCommandService.rejectDrop(request);
    }
}
