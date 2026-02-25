package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.FxRateSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class FxRateSystemLogService implements FxRateSystemLogUseCase {

    private static final String LOG_DETAIL_PREFIX = "Fx Rate";
    private static final String DETAIL_SEPARATOR = " ";

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId, SystemLogActionTypeCode actionType) {
        String logDetail = LOG_DETAIL_PREFIX + DETAIL_SEPARATOR + actionType.getName();
        String logDetailEn = LOG_DETAIL_PREFIX + DETAIL_SEPARATOR + actionType.getNameEn();
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.FX_RATE.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
