package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.BusinessCardCreateSystemLogUseCase;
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
public class BusinessCardCreateSystemLogService implements BusinessCardCreateSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId, String nodeBusinessName) {
        String logDetail = buildCreateLogDetail(nodeBusinessName, false);
        String logDetailEn = buildCreateLogDetail(nodeBusinessName, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.CREATE.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.BUSINESS_CARD.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** 사업 카드 생성 로그 상세. 예: "사업 카드 생성 (사업명)" */
    private static String buildCreateLogDetail(String nodeBusinessName, boolean forEn) {
        String menu = forEn ? SystemLogMenuTypeCode.BUSINESS_CARD.getNameEn() : SystemLogMenuTypeCode.BUSINESS_CARD.getName();
        String createLabel = forEn ? SystemLogActionTypeCode.CREATE.getNameEn() : SystemLogActionTypeCode.CREATE.getName();
        return menu + " " + createLabel + " (" + nodeBusinessName + ")";
    }
}
