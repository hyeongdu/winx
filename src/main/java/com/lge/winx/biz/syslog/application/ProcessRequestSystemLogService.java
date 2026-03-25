package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.ProcessRequestSystemLogUseCase;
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
public class ProcessRequestSystemLogService implements ProcessRequestSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(MeasureLevelCode level, ApprovalRequestTypeCode requestType, Long nodeBusinessId, Long nodeMeasureId) {
        String logDetail = buildRequestLogDetail(level, requestType, false);
        String logDetailEn = buildRequestLogDetail(level, requestType, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.REQUEST.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.PROCESS.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** Process 요청 로그 상세. 상세 내용만: "IL2 Drop", "IL3 레벨 상향" 등 */
    private static String buildRequestLogDetail(MeasureLevelCode level, ApprovalRequestTypeCode requestType, boolean forEn) {
        return level.getGateLevelName() + " " + (forEn ? requestType.getDisplayNameEn() : requestType.getDisplayName());
    }
}
