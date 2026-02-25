package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;

/**
 * Process 요청 취소 시스템 로그 저장 UseCase.
 */
public interface ProcessRequestCancelSystemLogUseCase {

    void save(MeasureLevelCode level, ApprovalRequestTypeCode requestType, Long nodeBusinessId, Long nodeMeasureId);
}
