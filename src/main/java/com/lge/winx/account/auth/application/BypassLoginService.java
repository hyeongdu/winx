package com.lge.winx.account.auth.application;

import com.lge.winx.account.auth.application.dto.LoginResult;
import com.lge.winx.account.auth.application.port.BypassLoginUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BypassLoginService implements BypassLoginUseCase {

    @Value("${sso.redirect-url:/}")
    private String ssoRedirectUrl;

    private final UserQueryPort userQueryPort;
    private final JwtProvider jwtProvider;

    @Override
    public LoginResult login(String userId) {
        User user = userQueryPort.findByUserCode(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ERROR_ID_INVALID));

        log.info("[BypassLogin] userId: {}, ifUserId: {}", userId, user.getIfUserId());

        String sessionId = UUID.randomUUID().toString();
        String subject = String.valueOf(user.getIfUserId());
        String accessToken = jwtProvider.generateToken(subject, sessionId);
        String refreshToken = jwtProvider.generateRefreshToken(subject, sessionId);

        return new LoginResult(accessToken, refreshToken, ssoRedirectUrl);
    }
}
