package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import java.util.List;

/** 레벨상향 승인 취소 UseCase. 순차 승인(IL2)에서만 가능, 본인이 승인한 건만 취소 가능, 다음 승인자가 REQUEST일 때만 취소 가능. */
public interface MeasureApprovalLevelUpApproveCancelUseCase {

    List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request);
}
