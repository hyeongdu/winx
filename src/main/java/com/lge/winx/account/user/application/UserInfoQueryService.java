package com.lge.winx.account.user.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.common.enums.GuestUser;
import com.lge.winx.account.user.application.port.UserInfoQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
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
    private final ComCodeQueryPort comCodeQueryPort;

    @Override
    public UserInfoResponse getUserInfo(String lang) {
        Long ifUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (GuestUser.GUEST.getSubject().equals(String.valueOf(ifUserId))) {
            return new UserInfoResponse(GuestUser.GUEST.getId(), GuestUser.GUEST.getName(), null, false);
        }
        User user = userQueryPort.findById(ifUserId).orElse(null);
        if (user == null) {
            return new UserInfoResponse(null, null, null, false);
        }

        Department department = comCodeQueryPort.findDepartmentByCode(user.getDepartmentCode()).orElse(null);
        String departmentName = null;
        if (department != null) {
            departmentName = "en".equalsIgnoreCase(lang) ? department.getNameEn() : department.getName();
        }

        boolean isAdmin = userBusinessRoleQueryUseCase.isSystemAdmin(ifUserId);
        return new UserInfoResponse(user.getId(), user.getName(), departmentName, isAdmin);
    }
}
