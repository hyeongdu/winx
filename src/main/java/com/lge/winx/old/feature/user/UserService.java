package com.lge.winx.old.feature.user;

import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.old.domain.common.CommonUserPermission;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.user.dto.LoginRequest;
import com.lge.winx.old.feature.user.dto.TmpUserDto;
import com.lge.winx.old.feature.user.dto.UserDto;
import com.lge.winx.old.feature.user.dto.UserSimpleDto;

import com.lge.winx.old.feature.common.jwt.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    private final JwtUtil jwtUtil;

    private final SessionService sessionService;

    private final UserQueryPort userQueryPort;

    private final UserBusinessQueryPort userBusinessQueryPort;

    public UserDto login(LoginRequest request) {
        return login(request, false);
    }

    public UserDto login(LoginRequest request, boolean force) {
        log.info("[UserService] Attempting login for ID: {}", request.getId());

        Optional<User> userOpt = userRepository.findByIdAndPassword(request.getId(), request.getPassword());

        if (userOpt.isEmpty()) {
            log.warn("[UserService] User not found or invalid password for ID: {}", request.getId());
            throw new RuntimeException("아이디 또는 비밀번호가 올바르지 않습니다.");
        }

        User user = userOpt.get();
        log.info("[UserService] User found: {}, useYn: {}", user.getId(), user.getUseYn());

        if (!user.getUseYn()) {
            log.warn("[UserService] User is not active: {}", user.getId());
            throw new RuntimeException("사용할 수 없는 계정입니다. 관리자에게 문의하세요.");
        }

        Optional<com.lge.winx.account.user.persistence.entity.User> tmpUserInfoOpt = userQueryPort.findById(request.getTmpId());
        if (tmpUserInfoOpt.isEmpty()) {
            log.warn("[UserService] Temporary user info not found for tmpId: {}", request.getTmpId());
            throw new RuntimeException("임시 사용자 정보를 찾을 수 없습니다.");
        }

        CommonUserPermission permission = user.getPermission();

        String roleCode = switch (permission.getPermissionCode()) {
            case 0 -> "02";
            case 1 -> "03";
            case 2 -> "04";
            case 3 -> "05";
            case 4 -> "01";
            case 5 -> "06";
            default -> throw new IllegalStateException("Unexpected value: " + permission.getPermissionCode());
        };


        com.lge.winx.account.user.persistence.entity.User tmpUserInfo = tmpUserInfoOpt.get();

        List<Long> activeBusinessIdsByUserId = userBusinessQueryPort.findActiveBusinessIdsByUserId(tmpUserInfo.getIfUserId());

        Long testBusinessId = 1L;

        if (!activeBusinessIdsByUserId.isEmpty()) {
            testBusinessId = activeBusinessIdsByUserId.get(0);
        }

//        Optional<String> roleCode = userBusinessQueryPort.findRoleCode(tmpUserInfo.getId(), testBusinessId);


        // Check if user has existing session
        boolean hasExistingSession = sessionService.hasActiveSession(user.getId());

        // If force is true or no existing session, create new session
        if (force || !hasExistingSession) {
            // Create new session (this will invalidate any existing session for single
            // sign-on)
            String sessionId = sessionService.createSession(user.getId());

            // Generate JWT token
            String token = jwtUtil.generateToken(user.getId(), sessionId);
            String tmpToken = jwtUtil.generateToken(tmpUserInfo, sessionId);
            log.debug("[UserService] Token generated, length: {}, userId: {}", token.length(), user.getId());

            TmpUserDto dto = new TmpUserDto();
            dto.setId(user.getId());
            dto.setName(user.getName());
            dto.setEmail(user.getEmail());
            dto.setCompany(user.getCompany());
            dto.setDepartment(user.getDepartment());
            // permission_code를 숫자로 설정
            dto.setPermissionCode(String.valueOf(user.getPermission().getPermissionCode()));
            dto.setPermissionName(user.getPermission().getPermissionName());
            dto.setToken(token);
            dto.setExpirationTime(jwtUtil.getExpirationTime());
            dto.setHasExistingSession(false);

            UserDto userDto = new UserDto();
            userDto.setId(String.valueOf(tmpUserInfo.getIfUserId()));
            userDto.setName(tmpUserInfo.getUserName());
            userDto.setEmail(tmpUserInfo.getMailAddr());
            userDto.setRoleCode(roleCode);
            userDto.setAccessToken(tmpToken);
            userDto.setRefreshToken(tmpToken);
            userDto.setExpirationTime(jwtUtil.getExpirationTime());
            userDto.setOldUser(dto);
            return userDto;


        } else {
            // Return user info without token (existing session detected)
            TmpUserDto dto = new TmpUserDto();
            dto.setId(user.getId());
            dto.setName(user.getName());
            dto.setEmail(user.getEmail());
            dto.setCompany(user.getCompany());
            dto.setDepartment(user.getDepartment());
            // permission_code를 숫자로 설정
            dto.setPermissionCode(String.valueOf(user.getPermission().getPermissionCode()));
            dto.setPermissionName(user.getPermission().getPermissionName());
            dto.setHasExistingSession(true);

            UserDto userDto = new UserDto();
            userDto.setId(String.valueOf(tmpUserInfo.getIfUserId()));
            userDto.setName(tmpUserInfo.getUserName());
            userDto.setEmail(tmpUserInfo.getMailAddr());
            userDto.setOldUser(dto);
            return userDto;
        }
    }

    public void logout(String userId) {
        sessionService.removeSession(userId);
    }

    public boolean validateSession(String userId, String sessionId) {
        return sessionService.validateSession(userId, sessionId);
    }

    /**
     * 권한 코드로 사용자 목록 조회
     */
    public List<UserSimpleDto> getUsersByPermissionCode(String permissionCode) {
        // permissionCode는 실제로는 permission_name (예: "PMO", "CONTROLLER" 등)
        List<User> users = userRepository.findByPermissionPermissionNameAndUseYnTrue(permissionCode);
        return users.stream()
                .map(user -> {
                    UserSimpleDto dto = new UserSimpleDto();
                    dto.setId(user.getId());
                    dto.setName(user.getName());
                    dto.setEmail(user.getEmail());
                    dto.setDepartment(user.getDepartment());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * 여러 권한 코드로 사용자 목록 조회
     */
    public List<UserSimpleDto> getUsersByPermissionCodes(List<String> permissionCodes) {
        // permissionCodes는 실제로는 permission_name 리스트 (예: ["PMO", "CONTROLLER"] 등)
        List<User> users = userRepository.findByPermissionPermissionNameInAndUseYnTrue(permissionCodes);
        return users.stream()
                .map(user -> {
                    UserSimpleDto dto = new UserSimpleDto();
                    dto.setId(user.getId());
                    dto.setName(user.getName());
                    dto.setEmail(user.getEmail());
                    dto.setDepartment(user.getDepartment());
                    return dto;
                })
                .collect(Collectors.toList());
    }
}
