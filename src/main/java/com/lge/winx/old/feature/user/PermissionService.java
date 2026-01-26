package com.lge.winx.old.feature.user;

import com.lge.winx.old.domain.common.CommonUserPermission;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.commoncode.repository.CommonUserPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

/**
 * 권한 체크를 위한 서비스
 * DB의 common_user_permissions 테이블을 기반으로 권한을 체크합니다.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PermissionService {

    private final CommonUserPermissionRepository permissionRepository;

    private final UserRepository userRepository;

    // 권한 이름 상수 (DB에서 조회하지만, 성능을 위해 상수로도 정의)
    public static final String PERMISSION_PMO = "PMO";
    public static final String PERMISSION_ADM = "ADM";
    public static final String PERMISSION_ADMIN = "ADMIN";
    public static final String PERMISSION_MEASURE_OWNER = "MEASURE_OWNER";
    public static final String PERMISSION_CONTROLLER = "CONTROLLER";
    public static final String PERMISSION_MODULE_LEADER = "MODULE_LEADER";
    public static final String PERMISSION_BOARD_COACH = "BOARD_COACH";

    // 권한 코드 상수
    public static final Integer PERMISSION_CODE_PMO = 3;
    public static final Integer PERMISSION_CODE_ADM = 5;
    public static final Integer PERMISSION_CODE_MEASURE_OWNER = 0;

    /**
     * 사용자가 특정 권한을 가지고 있는지 확인
     * 
     * @param userId         사용자 ID
     * @param permissionName 권한 이름 (예: "PMO", "ADM")
     * @return 권한이 있으면 true
     */
    public boolean hasPermission(String userId, String permissionName) {
        if (userId == null || permissionName == null) {
            return false;
        }

        // admin 계정은 모든 권한 허용
        if ("admin".equalsIgnoreCase(userId)) {
            return true;
        }

        User user = userRepository.findByIdWithPermission(userId).orElse(null);
        if (user == null || user.getPermission() == null) {
            return false;
        }

        return permissionName.equalsIgnoreCase(user.getPermission().getPermissionName());
    }

    /**
     * 사용자가 여러 권한 중 하나라도 가지고 있는지 확인
     * 
     * @param userId          사용자 ID
     * @param permissionNames 권한 이름 리스트
     * @return 권한이 있으면 true
     */
    public boolean hasAnyPermission(String userId, String... permissionNames) {
        if (userId == null || permissionNames == null || permissionNames.length == 0) {
            return false;
        }

        // admin 계정은 모든 권한 허용
        if ("admin".equalsIgnoreCase(userId)) {
            return true;
        }

        User user = userRepository.findByIdWithPermission(userId).orElse(null);
        if (user == null || user.getPermission() == null) {
            return false;
        }

        String userPermissionName = user.getPermission().getPermissionName();
        for (String permissionName : permissionNames) {
            if (permissionName.equalsIgnoreCase(userPermissionName)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 사용자가 PMO 또는 ADMIN 권한을 가지고 있는지 확인
     * 
     * @param userId 사용자 ID
     * @return PMO 또는 ADMIN 권한이 있으면 true
     */
    public boolean isPmoOrAdmin(String userId) {
        return hasAnyPermission(userId, PERMISSION_PMO, PERMISSION_ADM, PERMISSION_ADMIN);
    }

    /**
     * 사용자가 PMO 권한을 가지고 있는지 확인
     * 
     * @param userId 사용자 ID
     * @return PMO 권한이 있으면 true
     */
    public boolean isPmo(String userId) {
        return hasPermission(userId, PERMISSION_PMO);
    }

    /**
     * 사용자가 ADMIN 권한을 가지고 있는지 확인
     * 
     * @param userId 사용자 ID
     * @return ADMIN 권한이 있으면 true
     */
    public boolean isAdmin(String userId) {
        return hasAnyPermission(userId, PERMISSION_ADM, PERMISSION_ADMIN);
    }

    /**
     * 사용자가 MEASURE_OWNER 권한을 가지고 있는지 확인
     * 
     * @param userId 사용자 ID
     * @return MEASURE_OWNER 권한이 있으면 true
     */
    public boolean isMeasureOwner(String userId) {
        return hasPermission(userId, PERMISSION_MEASURE_OWNER);
    }

    /**
     * 권한 이름으로 권한 정보 조회 (DB에서)
     * 
     * @param permissionName 권한 이름
     * @return 권한 정보
     */
    public Optional<CommonUserPermission> getPermissionByName(String permissionName) {
        return permissionRepository.findByPermissionName(permissionName);
    }

    /**
     * 권한 코드로 권한 정보 조회 (DB에서)
     * 
     * @param permissionCode 권한 코드
     * @return 권한 정보
     */
    public Optional<CommonUserPermission> getPermissionByCode(Integer permissionCode) {
        return permissionRepository.findByPermissionCode(permissionCode);
    }

    /**
     * request attribute에서 권한 정보를 가져와서 체크
     * 
     * @param permissionName        권한 이름
     * @param requestPermissionName request에서 가져온 권한 이름
     * @param requestUserId         request에서 가져온 사용자 ID
     * @return 권한이 있으면 true
     */
    public boolean checkPermissionFromRequest(String permissionName, String requestPermissionName,
            String requestUserId) {
        // admin 계정은 모든 권한 허용
        if (requestUserId != null && "admin".equalsIgnoreCase(requestUserId)) {
            return true;
        }

        if (requestPermissionName == null) {
            return false;
        }

        return permissionName.equalsIgnoreCase(requestPermissionName);
    }

    /**
     * request attribute에서 PMO 또는 ADMIN 권한 체크
     * 
     * @param requestPermissionName request에서 가져온 권한 이름
     * @param requestUserId         request에서 가져온 사용자 ID
     * @return PMO 또는 ADMIN 권한이 있으면 true
     */
    public boolean isPmoOrAdminFromRequest(String requestPermissionName, String requestUserId) {
        // admin 계정은 모든 권한 허용
        if (requestUserId != null && "admin".equalsIgnoreCase(requestUserId)) {
            return true;
        }

        if (requestPermissionName == null) {
            return false;
        }

        return PERMISSION_PMO.equalsIgnoreCase(requestPermissionName) ||
                PERMISSION_ADM.equalsIgnoreCase(requestPermissionName) ||
                PERMISSION_ADMIN.equalsIgnoreCase(requestPermissionName);
    }

    /**
     * request attribute에서 PMO 권한 체크
     * 
     * @param requestPermissionName request에서 가져온 권한 이름
     * @param requestUserId         request에서 가져온 사용자 ID
     * @return PMO 권한이 있으면 true
     */
    public boolean isPmoFromRequest(String requestPermissionName, String requestUserId) {
        // admin 계정은 모든 권한 허용
        if (requestUserId != null && "admin".equalsIgnoreCase(requestUserId)) {
            return true;
        }

        if (requestPermissionName == null) {
            return false;
        }

        return PERMISSION_PMO.equalsIgnoreCase(requestPermissionName);
    }
}
