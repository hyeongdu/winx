package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import java.util.List;

/** DROP 승인 일괄 처리 UseCase */
public interface MeasureApprovalDropApproveUseCase {

    List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request);
}
