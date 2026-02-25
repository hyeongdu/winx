package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringExcelDownloadSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionMonitoringExcelDownloadSystemLogService implements SubmissionMonitoringExcelDownloadSystemLogUseCase {

    private static final SystemLogActionTypeCode ACTION_TYPE = SystemLogActionTypeCode.EXCEL_DOWNLOAD;

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId) {
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(ACTION_TYPE.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.SUBMISSION_MONITORING.getCode())
                .logDetail(ACTION_TYPE.getName())
                .logDetailEn(ACTION_TYPE.getNameEn())
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
