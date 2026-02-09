package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.RequestCancelRequest;

/** 레벨상향 승인 요청 취소 UseCase. 0번째 승인자(approval_order=1)가 REQUEST 상태일 때만 가능. */
public interface MeasureApprovalLevelUpRequestCancelUseCase {

    void execute(RequestCancelRequest request);
}
