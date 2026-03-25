package com.lge.winx.account.user.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.account.user.application.port.UserInfoQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserInfoQueryService implements UserInfoQueryUseCase {

    private final UserQueryPort userQueryPort;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Override
    public UserInfoResponse getUserInfo() {
        Long ifUserId = ContextInfoUtil.getContextMemberNoToLong();
        User user = userQueryPort.findById(ifUserId).orElse(null);
        if (user == null) {
            return new UserInfoResponse(null, null, false);
        }

        boolean isAdmin = userBusinessRoleQueryUseCase.isSystemAdmin(ifUserId);
        return new UserInfoResponse(user.getName(), user.getDepartmentCode(), isAdmin);
    }
}
