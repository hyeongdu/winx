package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import java.util.List;

/** 권한이관 반려 일괄 처리 UseCase */
public interface MeasureApprovalOwnerTransferRejectUseCase {

    List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request);
}
