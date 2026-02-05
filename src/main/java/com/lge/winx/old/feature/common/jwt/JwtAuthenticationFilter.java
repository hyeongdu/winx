package com.lge.winx.old.feature.common.jwt;

import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.user.UserRepository;
import com.lge.winx.old.feature.user.SessionService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    private final SessionService sessionService;

    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String requestURI = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = requestURI.substring(contextPath.length());
        String method = request.getMethod();

        log.debug("[JwtAuthenticationFilter] Processing request: {} {} (ContextPath: {}, RelativePath: {})",
                method, requestURI, contextPath, path);

        // Skip authentication for OPTIONS requests (CORS preflight)
        if ("OPTIONS".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip authentication for login endpoint and public endpoints
        // Note: path is relative to context-path, so it starts with /v1/ not /api/v1/
        if (path.startsWith("/v1/users/login") ||
                path.startsWith("/v1/users/refresh") ||
                path.startsWith("/v1/health") ||
                path.startsWith("/v2/users/login") ||
                path.startsWith("/")) {
            log.debug("[JwtAuthenticationFilter] Skipping authentication for public endpoint: {}", path);
            filterChain.doFilter(request, response);
            return;
        }

        // Allow Swagger/OpenAPI docs without authentication
        if (path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs") || path.startsWith("/swagger-resources")) {
            log.debug("[JwtAuthenticationFilter] Skipping authentication for Swagger/OpenAPI endpoint: {}", path);
            filterChain.doFilter(request, response);
            return;
        }

        String legacy = request.getHeader("Authorization");


        if (legacy == null || !legacy.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter()
                    .write("{\"error\":\"인증 정보가 없습니다. 다시 로그인해주세요.\",\"message\":\"인증 정보가 없습니다. 다시 로그인해주세요.\"}");
            return;
        }

        String token = legacy.substring(7).trim();

        // 토큰이 비어있는지 확인
        if (token == null || token.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter()
                    .write("{\"error\":\"토큰이 비어있습니다. 다시 로그인해주세요.\",\"message\":\"토큰이 비어있습니다. 다시 로그인해주세요.\"}");
            return;
        }

        // JWT 토큰 형식 검증 (최소한 3개의 부분으로 나뉘어야 함: header.payload.signature)
        String[] tokenParts = token.split("\\.");
        if (tokenParts.length < 3) {
            log.warn("[JwtAuthenticationFilter] Invalid token format. Token parts: {}, Token length: {}",
                    tokenParts.length, token.length());
            log.warn("[JwtAuthenticationFilter] Token preview (first 50 chars): {}",
                    (token.length() > 50 ? token.substring(0, 50) + "..." : token));
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                    "{\"error\":\"유효하지 않은 토큰 형식입니다. 다시 로그인해주세요.\",\"message\":\"유효하지 않은 토큰 형식입니다. 다시 로그인해주세요.\"}");
            return;
        }

        log.debug("[JwtAuthenticationFilter] Token received, length: {}, parts: {}", token.length(), tokenParts.length);

        try {
            String userId = jwtUtil.extractUserId(token);
            String sessionId = jwtUtil.extractSessionId(token);

            // Validate token expiration
            if (jwtUtil.isTokenExpired(token)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter()
                        .write("{\"error\":\"토큰이 만료되었습니다. 다시 로그인해주세요.\",\"message\":\"토큰이 만료되었습니다. 다시 로그인해주세요.\"}");
                return;
            }

//            // Validate session (single sign-on check)
//            if (!sessionService.validateSession(userId, sessionId)) {
//                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
//                response.setContentType("application/json");
//                response.setCharacterEncoding("UTF-8");
//                response.getWriter().write(
//                        "{\"error\":\"세션이 만료되었거나 유효하지 않습니다. 다시 로그인해주세요.\",\"message\":\"세션이 만료되었거나 유효하지 않습니다. 다시 로그인해주세요.\"}");
//                return;
//            }

            // Set user ID as request attribute for use in controllers
            request.setAttribute("userId", userId);
            request.setAttribute("sessionId", sessionId);
            setAuthenticationFromCookie(getCookieValue(request, "accessToken"));

            // Get user permissionCode from database
            try {
                // JOIN FETCH를 사용하여 permission을 함께 로드 (LazyInitializationException 방지)
                User user = userRepository.findByIdWithPermission(userId).orElse(null);
                if (user != null && user.getPermission() != null) {
                    // permission_name을 사용 (예: "PMO", "CONTROLLER", "MEASURE_OWNER" 등)
                    String permissionCode = user.getPermission().getPermissionName();
                    request.setAttribute("permissionCode", permissionCode);
                    log.debug("[JwtAuthenticationFilter] userId: {}, permissionCode: {}", userId, permissionCode);
                } else {
                    log.debug("[JwtAuthenticationFilter] userId: {}, user or permission is null", userId);
                }
            } catch (Exception e) {
                // If user lookup fails, continue without permissionCode
                // This allows the request to proceed, but permissionCode will be null
                log.warn("[JwtAuthenticationFilter] Error getting permissionCode for userId: {}", userId, e);
            }

        } catch (ExpiredJwtException e) {
            log.info("[JwtAuthenticationFilter] Token expired: {}", e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter()
                    .write("{\"error\":\"토큰이 만료되었습니다. 다시 로그인해주세요.\",\"message\":\"토큰이 만료되었습니다. 다시 로그인해주세요.\"}");
            return;
        } catch (MalformedJwtException e) {
            log.warn("[JwtAuthenticationFilter] Invalid token format: {}", e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter()
                    .write("{\"error\":\"유효하지 않은 토큰입니다. 다시 로그인해주세요.\",\"message\":\"유효하지 않은 토큰입니다. 다시 로그인해주세요.\"}");
            return;
        } catch (SignatureException e) {
            log.warn("[JwtAuthenticationFilter] Invalid token signature: {}", e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                    "{\"error\":\"토큰 서명이 유효하지 않습니다. 다시 로그인해주세요.\",\"message\":\"토큰 서명이 유효하지 않습니다. 다시 로그인해주세요.\"}");
            return;
        } catch (Exception e) {
            log.error("[JwtAuthenticationFilter] Authentication error: {}", e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                    "{\"error\":\"인증 처리 중 오류가 발생했습니다. 다시 로그인해주세요.\",\"message\":\"인증 처리 중 오류가 발생했습니다. 다시 로그인해주세요.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void setAuthenticationFromCookie(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            return;
        }
        try {
            String subject = jwtUtil.extractUserId(accessToken);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(subject, null, java.util.List.of( new SimpleGrantedAuthority("test")));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception e) {
            log.warn("[JwtAuthenticationFilter] Failed to set authentication from cookie token", e);
        }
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
}
