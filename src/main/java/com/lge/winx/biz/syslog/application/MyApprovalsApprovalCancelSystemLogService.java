package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.MyApprovalsApprovalCancelSystemLogUseCase;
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
public class MyApprovalsApprovalCancelSystemLogService implements MyApprovalsApprovalCancelSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(MeasureLevelCode level, ApprovalRequestTypeCode requestType, Long nodeBusinessId, Long nodeMeasureId) {
        String logDetail = buildLogDetail(level, requestType, false);
        String logDetailEn = buildLogDetail(level, requestType, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.APPROVAL_CANCEL.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.MY_APPROVALS.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** 상세 내용만: "IL1 레벨 상향 승인 취소" 등 */
    private static String buildLogDetail(MeasureLevelCode level, ApprovalRequestTypeCode requestType, boolean forEn) {
        String requestTypeLabel = forEn ? requestType.getDisplayNameEn() : requestType.getDisplayName();
        String cancelSuffix = forEn ? SystemLogActionTypeCode.APPROVAL_CANCEL.getNameEn() : SystemLogActionTypeCode.APPROVAL_CANCEL.getName();
        return level.getGateLevelName() + " " + requestTypeLabel + " " + cancelSuffix;
    }
}
