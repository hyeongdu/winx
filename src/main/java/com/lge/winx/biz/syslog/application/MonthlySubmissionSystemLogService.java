package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.monthlysubmission.MonthlySubmissionDetailCode;
import com.lge.winx.biz.syslog.application.port.MonthlySubmissionSystemLogUseCase;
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
public class MonthlySubmissionSystemLogService implements MonthlySubmissionSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(int month, Long nodeBusinessId, Long nodeMeasureId) {
        MonthlySubmissionDetailCode detail = MonthlySubmissionDetailCode.fromMonth(month);
        String logDetail = detail.getDisplayName();
        String logDetailEn = detail.getDisplayNameEn();
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.SUBMIT.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.MONTHLY_SUBMISSION.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }
}
