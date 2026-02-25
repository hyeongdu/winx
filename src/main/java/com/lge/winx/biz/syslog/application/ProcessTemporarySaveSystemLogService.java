package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.process.ProcessTemporarySaveDetailCode;
import com.lge.winx.biz.syslog.application.port.ProcessTemporarySaveSystemLogUseCase;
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
public class ProcessTemporarySaveSystemLogService implements ProcessTemporarySaveSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(ProcessTemporarySaveDetailCode detail, Long nodeBusinessId, Long nodeMeasureId) {
        String logDetail = buildTemporarySaveLogDetail(detail, false);
        String logDetailEn = buildTemporarySaveLogDetail(detail, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.TEMPORARY_SAVE.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.PROCESS.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** Process 임시저장 로그 상세. 상세 내용만: "Detailing plan", "Identification" 등 */
    private static String buildTemporarySaveLogDetail(ProcessTemporarySaveDetailCode detail, boolean forEn) {
        return forEn ? detail.getDisplayNameEn() : detail.getDisplayName();
    }
}
