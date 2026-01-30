package com.lge.winx.old.feature.user;

import com.lge.winx.old.feature.user.dto.LoginRequest;
import com.lge.winx.old.feature.user.dto.UserDto;
import com.lge.winx.old.feature.user.dto.UserSimpleDto;
import com.lge.winx.old.feature.user.dto.LoginResponse;

import com.lge.winx.old.feature.common.jwt.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.Duration;

@Slf4j
@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    private final JwtUtil jwtUtil;

    private final SessionService sessionService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        log.info("[UserController] Login request received for ID: {}", request.getId());
        UserDto user = userService.login(request, false);
        log.info("[UserController] Login successful for ID: {}", user.getId());
        ResponseCookie accessTokenCookie = buildCookie("accessToken", user.getAccessToken(), user.getExpirationTime());
        ResponseCookie refreshTokenCookie = buildCookie("refreshToken", user.getRefreshToken(), user.getExpirationTime());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString(), refreshTokenCookie.toString())
                .body(new LoginResponse(user));
    }

    @PostMapping("/login/force")
    public ResponseEntity<?> loginForce(@RequestBody LoginRequest request) {
        UserDto user = userService.login(request, true);
        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        String userId = (String) request.getAttribute("userId");
        if (userId != null) {
            userService.logout(userId);
        }
        Map<String, String> response = new HashMap<>();
        response.put("message", "Logged out successfully");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refreshToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.badRequest().build();
        }

        String token = authHeader.substring(7);

        String userId = jwtUtil.extractUserId(token);
        String sessionId = jwtUtil.extractSessionId(token);

        // Validate session
        if (!sessionService.validateSession(userId, sessionId)) {
            return ResponseEntity.status(401).build();
        }

        // Extend session
        sessionService.extendSession(userId, sessionId);

        // Generate new token
        String newToken = jwtUtil.generateToken(userId, sessionId);

        Map<String, Object> response = new HashMap<>();
        response.put("token", newToken);
        response.put("expirationTime", jwtUtil.getExpirationTime());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/extend")
    public ResponseEntity<Map<String, Object>> extendSession(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.badRequest().build();
        }

        String token = authHeader.substring(7);

        String userId = jwtUtil.extractUserId(token);
        String sessionId = jwtUtil.extractSessionId(token);

        // Validate and extend session
        if (!sessionService.extendSession(userId, sessionId)) {
            return ResponseEntity.status(401).build();
        }

        // Generate new token with extended expiration
        String newToken = jwtUtil.generateToken(userId, sessionId);

        Map<String, Object> response = new HashMap<>();
        response.put("token", newToken);
        response.put("expirationTime", jwtUtil.getExpirationTime());

        return ResponseEntity.ok(response);
    }

    private ResponseCookie buildCookie(String name, String value, Long expirationTimeMs) {
        if (value == null) {
            return ResponseCookie.from(name, "")
                    .path("/")
                    .maxAge(0)
                    .build();
        }
        long maxAgeSeconds = (expirationTimeMs == null) ? 0 : Duration.ofMillis(expirationTimeMs).getSeconds();
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }

    /**
     * 권한 코드로 사용자 목록 조회
     */
    @GetMapping("/by-permission/{permissionCode}")
    public ResponseEntity<List<UserSimpleDto>> getUsersByPermission(@PathVariable String permissionCode) {
        List<UserSimpleDto> users = userService.getUsersByPermissionCode(permissionCode);
        return ResponseEntity.ok(users);
    }

    /**
     * 여러 권한 코드로 사용자 목록 조회 (쉼표로 구분)
     */
    @GetMapping("/by-permissions")
    public ResponseEntity<List<UserSimpleDto>> getUsersByPermissions(@RequestParam List<String> permissionCodes) {
        List<UserSimpleDto> users = userService.getUsersByPermissionCodes(permissionCodes);
        return ResponseEntity.ok(users);
    }

    /**
     * 현재 사용자의 권한 정보 조회
     */
    @GetMapping("/my-permission")
    public ResponseEntity<Map<String, Object>> getMyPermission(HttpServletRequest request) {
        String userId = (String) request.getAttribute("userId");
        String permissionName = (String) request.getAttribute("permissionCode");

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("permissionName", permissionName);

        return ResponseEntity.ok(response);
    }



}
