package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;

/** 레벨상향 승인 일괄 처리 UseCase (레벨별 분기는 application에서 처리) */
public interface MeasureApprovalLevelUpApproveUseCase {

    void execute(ApproverCommandRequest request);
}
