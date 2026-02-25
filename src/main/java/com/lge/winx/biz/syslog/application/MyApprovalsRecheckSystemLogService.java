package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.MyApprovalsRecheckSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.common.enums.ComApprovalTypeCode;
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
public class MyApprovalsRecheckSystemLogService implements MyApprovalsRecheckSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(MeasureLevelCode level, ComApprovalTypeCode approvalType, Long nodeBusinessId, Long nodeMeasureId) {
        String logDetail = buildLogDetail(level, approvalType, false);
        String logDetailEn = buildLogDetail(level, approvalType, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.RECHECK.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.MY_APPROVALS.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** 상세 내용만: "권한 이관" / "IL1 레벨 상향" / "IL2 Drop" 등 */
    private static String buildLogDetail(MeasureLevelCode level, ComApprovalTypeCode approvalType, boolean forEn) {
        String typeName = forEn ? approvalType.getNameEn() : approvalType.getName();
        if (approvalType == ComApprovalTypeCode.AUTHORITY_TRANSFER) {
            return typeName;
        }
        return level.getGateLevelName() + " " + typeName;
    }
}
