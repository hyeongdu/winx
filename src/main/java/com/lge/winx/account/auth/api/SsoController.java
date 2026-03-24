package com.lge.winx.account.auth.api;

import com.lge.winx.account.auth.application.JwtProvider;
import com.lge.winx.account.auth.application.dto.LoginResult;
import com.lge.winx.account.auth.application.port.BypassLoginUseCase;
import com.lge.winx.account.auth.application.port.SsoLoginUseCase;
import com.lge.winx.account.auth.application.port.TokenRefreshUseCase;
import com.lge.winx.account.auth.application.dto.TokenResult;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@RestController
@RequestMapping("/v2/users")
@RequiredArgsConstructor
public class SsoController {

    private static final String COOKIE_ACCESS_TOKEN = "accessToken";
    private static final String COOKIE_REFRESH_TOKEN = "refreshToken";

    @Value("${sso.bypass:false}")
    private boolean ssoBypass;

    private final SsoLoginUseCase ssoLoginUseCase;
    private final BypassLoginUseCase bypassLoginUseCase;
    private final TokenRefreshUseCase tokenRefreshUseCase;
    private final JwtProvider jwtProvider;

    @GetMapping("/login")
    public ResponseEntity<Void> login(HttpServletRequest request) {
        try {
            if (ssoBypass) {
                throw new CustomApiException(BaseErrorCode.UNSUPPORTED_LOGIN_PROCESS);
            }
            LoginResult result = ssoLoginUseCase.login(
                    request.getParameter("ofcid"), request.getParameter("ofcdata"));

            return ResponseEntity.status(302)
                    .header(HttpHeaders.SET_COOKIE,
                            buildCookie(COOKIE_ACCESS_TOKEN, result.accessToken(), jwtProvider.getExpiration() / 1000).toString(),
                            buildCookie(COOKIE_REFRESH_TOKEN, result.refreshToken(), jwtProvider.getRefreshExpiration() / 1000).toString())
                    .header(HttpHeaders.LOCATION, result.redirectUrl())
                    .build();
        } catch (Exception e) {
            log.error("Login failed", e);
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, "/api/be/?error=" + urlEncode(e.getMessage()))
                    .build();
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Void> bypassLogin(@RequestParam String userId) {
        try {
            if (!ssoBypass) {
                throw new CustomApiException(BaseErrorCode.UNSUPPORTED_LOGIN_PROCESS);
            }
            LoginResult result = bypassLoginUseCase.login(userId);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE,
                            buildCookie(COOKIE_ACCESS_TOKEN, result.accessToken(), jwtProvider.getExpiration() / 1000).toString(),
                            buildCookie(COOKIE_REFRESH_TOKEN, result.refreshToken(), jwtProvider.getRefreshExpiration() / 1000).toString())
//                    .header(HttpHeaders.LOCATION, result.redirectUrl())
                    .build();
        } catch (Exception e) {
            log.error("Bypass login failed", e);
//            return ResponseEntity.status(302)
//                    .header(HttpHeaders.LOCATION, "/api/be/?error=" + urlEncode(e.getMessage()))
//                    .build();
            throw e;
        }
    }

    @PostMapping("/token/refresh")
    public ResponseEntity<Void> refreshToken(
            @CookieValue(value = COOKIE_ACCESS_TOKEN, required = false) String accessToken) {
        if (accessToken == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        TokenResult result = tokenRefreshUseCase.refresh(accessToken);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        buildCookie(COOKIE_ACCESS_TOKEN, result.accessToken(), jwtProvider.getExpiration() / 1000).toString(),
                        buildCookie(COOKIE_REFRESH_TOKEN, result.refreshToken(), jwtProvider.getRefreshExpiration() / 1000).toString())
                .build();
    }

    private ResponseCookie buildCookie(String name, String value, long maxAgeSeconds) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(false)
                .path("/")
                .sameSite("Lax")
                .maxAge(maxAgeSeconds)
                .build();
    }

    private String urlEncode(String value) {
        if (value == null) return "";
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
