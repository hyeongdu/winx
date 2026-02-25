package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.lookuptable.LookupTableDetailCode;
import com.lge.winx.biz.syslog.application.port.LookupTableSystemLogUseCase;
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
public class LookupTableSystemLogService implements LookupTableSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(SystemLogActionTypeCode actionType, LookupTableDetailCode itemName) {
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(null)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.LOOKUP_TABLE.getCode())
                .logDetail(itemName.getDisplayName())
                .logDetailEn(itemName.getDisplayNameEn())
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
