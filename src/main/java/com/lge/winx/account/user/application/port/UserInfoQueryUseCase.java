package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.api.dto.UserInfoResponse;

public interface UserInfoQueryUseCase {

    UserInfoResponse getUserInfo(String lang);
}
