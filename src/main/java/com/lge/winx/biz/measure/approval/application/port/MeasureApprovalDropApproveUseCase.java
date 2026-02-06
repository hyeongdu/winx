package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;

/** DROP 승인 일괄 처리 UseCase */
public interface MeasureApprovalDropApproveUseCase {

    void execute(ApproverCommandRequest request);
}
