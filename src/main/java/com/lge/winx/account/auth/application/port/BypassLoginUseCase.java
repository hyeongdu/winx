package com.lge.winx.account.auth.application.port;

import com.lge.winx.account.auth.application.dto.LoginResult;

public interface BypassLoginUseCase {

    /**
     * SSO 없이 userId만으로 로그인 (local/dev 전용)
     *
     * @param userId 로그인할 사용자 ID
     * @return 발급된 JWT 토큰 및 리다이렉트 URL
     */
    LoginResult login(String userId);
}
