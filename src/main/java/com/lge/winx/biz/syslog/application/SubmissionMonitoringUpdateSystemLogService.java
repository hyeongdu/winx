package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringUpdateSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionMonitoringUpdateSystemLogService implements SubmissionMonitoringUpdateSystemLogUseCase {

    private static final String LOG_DETAIL_KO_PREFIX = "일괄 메일 발송: ";
    private static final String LOG_DETAIL_KO_SUFFIX = " 건";
    private static final String LOG_DETAIL_EN_PREFIX = "Batch mail sent: ";

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId, int sendMailCount) {
        String logDetail = LOG_DETAIL_KO_PREFIX + sendMailCount + LOG_DETAIL_KO_SUFFIX;
        String logDetailEn = LOG_DETAIL_EN_PREFIX + sendMailCount;
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(SystemLogActionTypeCode.UPDATE.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.SUBMISSION_MONITORING.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
