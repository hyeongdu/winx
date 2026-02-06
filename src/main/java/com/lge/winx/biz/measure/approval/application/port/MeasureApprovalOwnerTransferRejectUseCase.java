package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;

/** 권한이관 반려 일괄 처리 UseCase */
public interface MeasureApprovalOwnerTransferRejectUseCase {

    void execute(ApproverCommandRequest request);
}
