package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;

/**
 * My Approvals 승인 취소 시스템 로그 저장 UseCase.
 * 상세: "IL1 레벨 상향 승인 취소" 등
 */
public interface MyApprovalsApprovalCancelSystemLogUseCase {

    void save(MeasureLevelCode level, ApprovalRequestTypeCode requestType, Long nodeBusinessId, Long nodeMeasureId);
}
