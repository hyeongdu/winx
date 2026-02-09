package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;

/** Measure 폐기(drop) 승인 요청 UseCase */
public interface MeasureDropApprovalRequestUseCase {

    NodeMeasureResponse execute(CreateMeasureDropApprovalRequest request);
}
