package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.updateactfc.UpdateActFcDetailCode;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.UpdateActFcSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UpdateActFcSystemLogService implements UpdateActFcSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(SystemLogActionTypeCode actionType, UpdateActFcDetailCode detail,
                     Long nodeBusinessId, Long nodeMeasureId) {
        if (actionType != SystemLogActionTypeCode.CREATE && actionType != SystemLogActionTypeCode.UPDATE
                && actionType != SystemLogActionTypeCode.DELETE) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        String logDetail = buildLogDetail(detail, false);
        String logDetailEn = buildLogDetail(detail, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.UPDATE_ACT_FC.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** Update(Act/Fc) 로그 상세. 상세 내용만: "Task", "Information Fields", "Potential" */
    private static String buildLogDetail(UpdateActFcDetailCode detail, boolean forEn) {
        return forEn ? detail.getDisplayNameEn() : detail.getDisplayName();
    }
}
