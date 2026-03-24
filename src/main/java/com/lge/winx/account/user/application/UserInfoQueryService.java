package com.lge.winx.account.user.application;

import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.account.user.application.port.UserInfoQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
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

    @Override
    public UserInfoResponse getUserInfo() {
        Long ifUserId = ContextInfoUtil.getContextMemberNoToLong();
        User user = userQueryPort.findById(ifUserId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ERROR_ID_INVALID));

        return new UserInfoResponse(user.getUserName(), user.getDepartmentCode());
    }
}
