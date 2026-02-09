package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.LevelUpApprovalRequestCommand;

/** 레벨상향 승인 요청 UseCase (IL1~IL4 통합). */
public interface LevelUpApprovalRequestUseCase {

    NodeMeasureResponse execute(LevelUpApprovalRequestCommand command);
}
