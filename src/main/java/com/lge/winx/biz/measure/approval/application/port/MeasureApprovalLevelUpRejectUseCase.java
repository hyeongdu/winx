package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import java.util.List;

/** 레벨상향 반려 일괄 처리 UseCase */
public interface MeasureApprovalLevelUpRejectUseCase {

    List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request);
}
