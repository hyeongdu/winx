package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.ProfileSystemLogUseCase;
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
public class ProfileSystemLogService implements ProfileSystemLogUseCase {

    private static final String LOG_DETAIL_KO = "프로필";
    private static final String LOG_DETAIL_EN = "Profile";

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save() {
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(null)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(SystemLogActionTypeCode.UPDATE.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.PROFILE.getCode())
                .logDetail(LOG_DETAIL_KO)
                .logDetailEn(LOG_DETAIL_EN)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
