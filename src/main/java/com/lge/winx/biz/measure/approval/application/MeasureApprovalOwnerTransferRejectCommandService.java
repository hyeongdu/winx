package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferRejectUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 권한이관 반려 UseCase 구현 — 공통 로직은 {@link MeasureApprovalApproverCommandService}에 위임. */
@Service
@RequiredArgsConstructor
public class MeasureApprovalOwnerTransferRejectCommandService implements MeasureApprovalOwnerTransferRejectUseCase {

    private final MeasureApprovalApproverCommandService approverCommandService;

    @Override
    public void execute(ApproverCommandRequest request) {
        approverCommandService.rejectOwnerTransfer(request);
    }
}
