package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;

/**
 * My Approvals 승인 시스템 로그 저장 UseCase.
 * 권한 이관 시 level은 null, 레벨 상향/Drop 시 level 필수.
 */
public interface MyApprovalsApproveSystemLogUseCase {

    void save(MeasureLevelCode level, ComApprovalTypeCode approvalType, Long nodeBusinessId, Long nodeMeasureId);
}
