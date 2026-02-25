package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.UserInformationCrudSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserInformationCrudSystemLogService implements UserInformationCrudSystemLogUseCase {

    private static final String DETAIL_SEPARATOR = " ";

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(Long nodeBusinessId, SystemLogActionTypeCode actionType, String userName, String positionKo, String positionEn) {
        String logDetail = buildDetail(userName, positionKo);
        String logDetailEn = buildDetail(userName, positionEn);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .systemLogActionTypeCode(actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.USER_INFORMATION.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** 상세: "사용자이름 직책" 포맷으로 조합 */
    private static String buildDetail(String userName, String position) {
        if (userName == null && position == null) {
            return "";
        }
        if (userName == null || userName.isBlank()) {
            return position != null ? position : "";
        }
        if (position == null || position.isBlank()) {
            return userName;
        }
        return userName + DETAIL_SEPARATOR + position;
    }
}
