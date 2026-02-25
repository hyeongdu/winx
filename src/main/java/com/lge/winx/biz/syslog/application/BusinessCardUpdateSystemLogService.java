package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.businesscard.SysLogBusinessCardDetailCode;
import com.lge.winx.biz.syslog.application.port.BusinessCardUpdateSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessCardUpdateSystemLogService implements BusinessCardUpdateSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(List<SysLogBusinessCardDetailCode> details, Long nodeBusinessId, String nodeBusinessName) {
        String logDetail = buildUpdateLogDetail(details, nodeBusinessName, false);
        String logDetailEn = buildUpdateLogDetail(details, nodeBusinessName, true);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .systemLogActionTypeCode(SystemLogActionTypeCode.UPDATE.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.BUSINESS_CARD.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** 사업 카드 수정 로그 상세. 예: "사업 카드 수정 : 표시상태, 사업이름 (사업명)" */
    private static String buildUpdateLogDetail(List<SysLogBusinessCardDetailCode> details, String nodeBusinessName, boolean forEn) {
        String menu = forEn ? SystemLogMenuTypeCode.BUSINESS_CARD.getNameEn() : SystemLogMenuTypeCode.BUSINESS_CARD.getName();
        String updateLabel = forEn ? SystemLogActionTypeCode.UPDATE.getNameEn() : SystemLogActionTypeCode.UPDATE.getName();
        String prefix = menu + " " + updateLabel;
        String joined = details.stream()
                .map(d -> forEn ? d.getDisplayNameEn() : d.getDisplayName())
                .collect(Collectors.joining(", "));
        return prefix + " : " + joined + " (" + nodeBusinessName + ")";
    }
}
