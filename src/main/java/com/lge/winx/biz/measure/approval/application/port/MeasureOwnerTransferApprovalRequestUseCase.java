package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;

/** Measure 권한(Owner) 이관 승인 요청 UseCase */
public interface MeasureOwnerTransferApprovalRequestUseCase {

    void execute(CreateMeasureOwnerTransferApprovalRequest request);
}
