package com.lge.winx.account.auth.application;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class JwtCookieAuthenticationFilter extends OncePerRequestFilter {

    private static final String COOKIE_ACCESS_TOKEN = "accessToken";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String requestURI = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = requestURI.substring(contextPath.length());
        String method = request.getMethod();

        log.debug("[JwtCookieAuthenticationFilter] Processing request: {} {}", method, path);

        // Skip OPTIONS (CORS preflight)
        if ("OPTIONS".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip public endpoints
        if (path.startsWith("/v1/users/login") ||
                path.startsWith("/v1/users/refresh") ||
                path.startsWith("/v1/health") ||
                path.startsWith("/v2/users/login") ||
                path.startsWith("/v2/users/token/refresh") ||
                path.startsWith("/v2/mail/email-redirect")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip Swagger/OpenAPI
        if (path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs") || path.startsWith("/swagger-resources")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = getCookieValue(request, COOKIE_ACCESS_TOKEN);

        if (token == null || token.isBlank()) {
            writeUnauthorized(response, "인증 정보가 없습니다. 다시 로그인해주세요.");
            return;
        }

        try {
            if (jwtProvider.isTokenExpired(token)) {
                writeUnauthorized(response, "토큰이 만료되었습니다. 다시 로그인해주세요.");
                return;
            }

            String userId = jwtProvider.extractUserId(token);
            String sessionId = jwtProvider.extractSessionId(token);
            String ssoId = jwtProvider.extractClaim(token, claims -> claims.get("ssoId", String.class));

            log.info("[VISITOR] 인증 사용자 - userId: {}, ssoId: {}", userId, ssoId);

            request.setAttribute("userId", userId);
            request.setAttribute("sessionId", sessionId);
            request.setAttribute("ssoId", ssoId);


            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userId, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
            SecurityContextHolder.getContext().setAuthentication(authentication);


        } catch (ExpiredJwtException e) {
            log.info("[JwtCookieAuthenticationFilter] Token expired: {}", e.getMessage());
            writeUnauthorized(response, "토큰이 만료되었습니다. 다시 로그인해주세요.");
            return;
        } catch (MalformedJwtException e) {
            log.warn("[JwtCookieAuthenticationFilter] Invalid token format: {}", e.getMessage());
            writeUnauthorized(response, "유효하지 않은 토큰입니다. 다시 로그인해주세요.");
            return;
        } catch (SignatureException e) {
            log.warn("[JwtCookieAuthenticationFilter] Invalid token signature: {}", e.getMessage());
            writeUnauthorized(response, "토큰 서명이 유효하지 않습니다. 다시 로그인해주세요.");
            return;
        } catch (Exception e) {
            log.error("[JwtCookieAuthenticationFilter] Authentication error: {}", e.getMessage(), e);
            writeUnauthorized(response, "인증 처리 중 오류가 발생했습니다. 다시 로그인해주세요.");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"" + message + "\",\"message\":\"" + message + "\"}");
    }
}
