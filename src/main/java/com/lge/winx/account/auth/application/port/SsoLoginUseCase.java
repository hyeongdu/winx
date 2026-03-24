package com.lge.winx.account.auth.application.port;

import com.lge.winx.account.auth.application.dto.LoginResult;

public interface SsoLoginUseCase {

    /**
     * LG SSO 인증 처리
     *
     * @param ofcId   SSO에서 전달된 암호화된 사용자 ID (ofcid 파라미터)
     * @param ofcData SSO에서 전달된 암호화된 사용자 데이터 (ofcdata 파라미터)
     * @return 발급된 JWT 토큰 및 리다이렉트 URL
     */
    LoginResult login(String ofcId, String ofcData);
}
