package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.MyApprovalsExcelDownloadSystemLogUseCase;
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
public class MyApprovalsExcelDownloadSystemLogService implements MyApprovalsExcelDownloadSystemLogUseCase {

    private static final String LOG_DETAIL_KO = "엑셀 다운로드";
    private static final String LOG_DETAIL_EN = "Excel Download";

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId) {
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(SystemLogActionTypeCode.EXCEL_DOWNLOAD.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.MY_APPROVALS.getCode())
                .logDetail(LOG_DETAIL_KO)
                .logDetailEn(LOG_DETAIL_EN)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
