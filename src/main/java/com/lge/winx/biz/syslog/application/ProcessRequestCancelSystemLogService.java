package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.ProcessRequestCancelSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProcessRequestCancelSystemLogService implements ProcessRequestCancelSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(MeasureLevelCode level, ApprovalRequestTypeCode requestType, Long nodeBusinessId, Long nodeMeasureId) {
        String logDetail = buildRequestCancelLogDetail(level, requestType, false);
        String logDetailEn = buildRequestCancelLogDetail(level, requestType, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.REQUEST_CANCEL.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.PROCESS.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** Process 요청 취소 로그 상세. 상세 내용만: "IL2 레벨 상향 요청 취소" 등 */
    private static String buildRequestCancelLogDetail(MeasureLevelCode level, ApprovalRequestTypeCode requestType, boolean forEn) {
        String requestTypeLabel = forEn ? requestType.getDisplayNameEn() : requestType.getDisplayName();
        String cancelSuffix = forEn ? SystemLogActionTypeCode.REQUEST_CANCEL.getNameEn() : SystemLogActionTypeCode.REQUEST_CANCEL.getName();
        return level.getGateLevelName() + " " + requestTypeLabel + " " + cancelSuffix;
    }
}
