package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.NoticeSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class NoticeSystemLogService implements NoticeSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(SystemLogActionTypeCode actionType, String noticeTitleKo, String noticeTitleEn, List<Long> nodeBusinessIds) {
        String logDetail = nullToEmpty(noticeTitleKo);
        String logDetailEn = nullToEmpty(noticeTitleEn);
        List<Long> ids = (nodeBusinessIds != null && !nodeBusinessIds.isEmpty())
                ? nodeBusinessIds
                : Collections.singletonList(null);

        for (Long nodeBusinessId : ids) {
            SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                    .nodeBusinessId(nodeBusinessId)
                    .nodeMeasureId(null)
                    .systemLogActionTypeCode(actionType.getCode())
                    .systemLogMenuTypeCode(SystemLogMenuTypeCode.NOTICE.getCode())
                    .logDetail(logDetail)
                    .logDetailEn(logDetailEn)
                    .regId(ContextInfoUtil.getContextMemberNoToString())
                    .build();
            saveSystemLogUseCase.save(command);
        }
    }

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}
