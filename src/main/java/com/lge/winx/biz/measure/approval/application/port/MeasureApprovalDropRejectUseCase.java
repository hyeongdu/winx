package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;

/** DROP 반려 일괄 처리 UseCase */
public interface MeasureApprovalDropRejectUseCase {

    void execute(ApproverCommandRequest request);
}
