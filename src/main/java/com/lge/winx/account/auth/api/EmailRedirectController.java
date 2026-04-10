package com.lge.winx.account.auth.api;

import com.lge.winx.account.auth.application.JwtProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/users")
@RequiredArgsConstructor
public class EmailRedirectController {

    private static final String COOKIE_ACCESS_TOKEN = "accessToken";

    @Value("${sso.url}")
    private String ssoLoginUrl;

    private final JwtProvider jwtProvider;

    @GetMapping("/email-redirect")
    public ResponseEntity<Void> emailRedirect(
            HttpServletRequest request,
            @RequestParam String targetUrl) {

        String accessToken = getCookieValue(request, COOKIE_ACCESS_TOKEN);

        if (accessToken != null && !accessToken.isBlank() && !jwtProvider.isTokenExpired(accessToken)) {
            log.info("[EmailRedirect] Valid token, redirecting to: {}", targetUrl);
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, targetUrl)
                    .build();
        }

        String redirectToSso = ssoLoginUrl + "?relay=" + URLEncoder.encode(targetUrl, StandardCharsets.UTF_8);
        log.info("[EmailRedirect] No valid token, redirecting to SSO: {}", redirectToSso);
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, redirectToSso)
                .build();
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }
}
