package com.lge.winx.account.auth.api;

import com.lge.winx.account.auth.application.JwtProvider;
import com.lge.winx.account.auth.application.dto.LoginResult;
import com.lge.winx.account.auth.application.port.BypassLoginUseCase;
import com.lge.winx.account.auth.application.port.SsoLoginUseCase;
import com.lge.winx.account.auth.application.port.TokenRefreshUseCase;
import com.lge.winx.account.auth.application.dto.TokenResult;
import com.lge.winx.common.enums.GuestUser;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CookieValue;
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

    @Value("${sso.url}")
    private String ssoUrl;

    @Value("${sso.cookie-secure}")
    private boolean cookieSecure;

    private final SsoLoginUseCase ssoLoginUseCase;
    private final BypassLoginUseCase bypassLoginUseCase;
    private final TokenRefreshUseCase tokenRefreshUseCase;
    private final JwtProvider jwtProvider;
    private final Environment environment;

    @PostConstruct
    public void logCookieConfig() {
        log.info("[SsoController] cookie-secure={}", cookieSecure);
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(HttpServletRequest request,
            @RequestParam(required = false) String userId) {

        String relay = request.getParameter("relay");

        if (ssoBypass) {
            LoginResult result = bypassLoginUseCase.login(userId);
            return ResponseEntity.ok()
                    .headers(buildTokenCookieHeaders(result.accessToken(), result.refreshToken()))
                    .build();
        }

        try {
            LoginResult result = ssoLoginUseCase.login(
                    request.getParameter("ofcid"), request.getParameter("ofcdata"));
            String redirectTo = (relay != null && !relay.isBlank()) ? relay : result.redirectUrl();
            return ResponseEntity.status(302)
                    .headers(buildTokenCookieHeaders(result.accessToken(), result.refreshToken()))
                    .header(HttpHeaders.LOCATION, redirectTo)
                    .build();
        } catch (Exception e) {
            log.error("Login failed", e);
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, "/api/be/?error=" + urlEncode(e.getMessage()))
                    .build();
        }
    }

    @PostMapping("/login/guest")
    public ResponseEntity<Void> guestLogin() {
        if (!environment.matchesProfiles("local | dev")) {
            throw new CustomApiException(BaseErrorCode.UNSUPPORTED_LOGIN_PROCESS);
        }
        String sessionId = UUID.randomUUID().toString();
        String accessToken = jwtProvider.generateToken(GuestUser.GUEST.getSubject(), sessionId);
        String refreshToken = jwtProvider.generateRefreshToken(GuestUser.GUEST.getSubject(), sessionId);
        return ResponseEntity.ok()
                .headers(buildTokenCookieHeaders(accessToken, refreshToken))
                .build();
    }

    @PostMapping("/token/refresh")
    public ResponseEntity<Void> refreshToken(
            @CookieValue(value = COOKIE_REFRESH_TOKEN, required = false) String refreshToken) {
        try {
            TokenResult result = tokenRefreshUseCase.refresh(refreshToken);
            return ResponseEntity.ok()
                    .headers(buildTokenCookieHeaders(result.accessToken(), result.refreshToken()))
                    .build();
        } catch (CustomApiException e) {
            if (environment.matchesProfiles("local | dev")) {
                throw e;
            }
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, ssoUrl)
                    .build();
        }
    }

    private HttpHeaders buildTokenCookieHeaders(String accessToken, String refreshToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.SET_COOKIE,
                buildCookie(COOKIE_ACCESS_TOKEN, accessToken, jwtProvider.getExpiration() / 1000).toString());
        headers.add(HttpHeaders.SET_COOKIE,
                buildCookie(COOKIE_REFRESH_TOKEN, refreshToken, jwtProvider.getRefreshExpiration() / 1000).toString());
        return headers;
    }

    private ResponseCookie buildCookie(String name, String value, long maxAgeSeconds) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieSecure)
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
