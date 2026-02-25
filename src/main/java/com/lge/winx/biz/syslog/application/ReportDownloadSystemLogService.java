package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.ReportDownloadSystemLogUseCase;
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
public class ReportDownloadSystemLogService implements ReportDownloadSystemLogUseCase {

    private static final String LOG_DETAIL_PREFIX_KO = "즐겨찾기 ";
    private static final String LOG_DETAIL_PREFIX_EN = "Favorite ";

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId, SystemLogActionTypeCode actionType) {
        String logDetail = buildLogDetail(actionType, false);
        String logDetailEn = buildLogDetail(actionType, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.REPORT_DOWNLOAD.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    private static String buildLogDetail(SystemLogActionTypeCode actionType, boolean forEn) {
        if (actionType == SystemLogActionTypeCode.EXCEL_DOWNLOAD) {
            return forEn ? actionType.getNameEn() : actionType.getName();
        }
        String prefix = forEn ? LOG_DETAIL_PREFIX_EN : LOG_DETAIL_PREFIX_KO;
        return prefix + (forEn ? actionType.getNameEn() : actionType.getName());
    }
}
