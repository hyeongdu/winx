package com.lge.winx.biz.syslog.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.MeasureListDropSystemLogUseCase;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure List Drop 액션 시스템 로그 저장 UseCase 구현.
 * 메뉴=Measure List(07), 액션=DROP(14), 상세={롤명} Drop으로 system_log 저장.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureListDropSystemLogService implements MeasureListDropSystemLogUseCase {

    private static final String FALLBACK_ROLE_NAME = "";

    private final SaveSystemLogUseCase saveSystemLogUseCase;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public void save(Long nodeMeasureId, Long nodeBusinessId) {
        String regId = ContextInfoUtil.getContextMemberNoToString();
        String roleName = resolveRoleName(nodeBusinessId);
        String statusName = ComMeasureStatusCode.DROP.getName();
        String logDetail = roleName + " " + statusName;
        String logDetailEn = roleName + " " + statusName;

        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .regId(regId)
                .nodeMeasureId(nodeMeasureId)
                .nodeBusinessId(nodeBusinessId)
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.MEASURE.getCode())
                .systemLogActionTypeCode(SystemLogActionTypeCode.DROP.getCode())
                .logDetail(logDetail)
                .logDetailEn(logDetailEn)
                .build();
        saveSystemLogUseCase.save(command);
    }

    private String resolveRoleName(Long nodeBusinessId) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null || nodeBusinessId == null) {
            return FALLBACK_ROLE_NAME;
        }
        Optional<Role> role = userBusinessRoleResolver.findRole(userId, nodeBusinessId);
        return role.map(Role::getName).orElse(FALLBACK_ROLE_NAME);
    }
}
