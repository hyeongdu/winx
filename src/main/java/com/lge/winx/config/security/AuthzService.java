package com.lge.winx.config.security;

import com.lge.winx.account.access.persistence.port.FunctionRolePermissionQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.projection.NodeMeasureStaffingProjection;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service("authzService")
@Slf4j
@RequiredArgsConstructor
public class AuthzService {

    private final UserBusinessQueryPort userBusinessQueryPort;
    // TODO: function_role_permission
    // TODO: Redis 캐시로 이관 (key: functionCode, value: 접근 가능한 roleCode 집합)
    // TODO: 정책 변경 시 캐시 무효화 전략을 함께 적용합니다.
    private final FunctionRolePermissionQueryPort functionRolePermissionQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    /**
     * 정책 1) Business 단위 기능 권한 검증.
     *
     * 처리 순서:
     * 1) Security Context(JWT 인증 principal)에서 userId 조회
     * 2) (userId, businessId) 기준으로 활성 user_business 조회
     * 3) role_code가 enum(Role)에 매핑되지 않으면 시스템/정책 데이터 오류로 500 처리
     * 4) function_role_permission(role_code, function_code, is_accessible=true) 확인
     * 5) 접근 가능하면 true, 아니면 false 반환(-> @PreAuthorize에서 403)
     */
    public boolean canAccessBusinessFunction(Long businessId, String functionCode) {
        Optional<AuthContext> authContextOpt = resolveAuthContext(businessId);
        if (authContextOpt.isEmpty()) {
            return false;
        }
        AuthContext authContext = authContextOpt.get();
        return functionRolePermissionQueryPort.existsAccessible(authContext.myRoleCode(), functionCode);
    }

    /**
     * 정책 2) Measure 단위 기능 권한 검증.
     *
     * Step 0) 활성 user_business에서 내 role 확인 (없으면 false/403)
     * Step 1) functionCode에 허용된 role 집합 확인 (비어있으면 false/403)
     * Step 2)  PMO/Admin 특례:
     *   - user_business에서 내 role이 PMO 또는 ADMIN이고, (MEASURE관련 function) code role에 PMO가 있으면 true
     * Step 3) 일반 케이스:
     *   - eligibleRoles = 내 role + 하위 role (level <= myRole.level) - USER BUSINESS 내의 ROLE
     *   - effectiveRoles = allowedRoles ∩ eligibleRoles (비어있으면 false/403) - FUNCTION CODE ROLE AND USER BUSINESS ROLE
     *   - measure staffing 조회 후 role-컬럼 매핑으로 사용자 일치 여부 확인 - effectiveRoles - measure staffing role에 등록되어 있다면 통과
     *
     * 404 규칙은 Step 3 진입 시점에만 평가:
     * - measure 미존재 -> 404
     * - measure의 businessId 불일치 -> 404
     */
    public boolean canAccessMeasureFunction(Long businessId, String functionCode, Long measureId) {
        Optional<AuthContext> authContextOpt = resolveAuthContext(businessId);
        if (authContextOpt.isEmpty()) {
            return false;
        }
        AuthContext authContext = authContextOpt.get();

        // 이 기능의 허용된 role
        Set<Role> allowedRolesForFunction = resolveAllowedRoles(functionCode);
        if (allowedRolesForFunction.isEmpty()) {
            log.error("===> [Authz] functionCode에 대한 접근 가능 role 정책이 비어있습니다. functionCode={}", functionCode);
            throw new CustomApiException(BaseErrorCode.AUTHZ_FUNCTION_POLICY_MISSING);
        }

        if (isPmoOrAdmin(authContext.myRole()) && allowedRolesForFunction.contains(Role.PMO)) {
            return true;
        }

        NodeMeasureStaffingProjection staffing = nodeMeasureQueryPort.findStaffingByMeasureId(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        if (!businessId.equals(staffing.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
        }

        // 내 role + 내 하위 role 전체
        Set<Role> eligibleRoles = Role.valuesByLevelLessOrEqual(authContext.myRole());
        // 기능 정책상 허용된 role 중에서, 내가 수행 가능한 role 
        Set<Role> effectiveRoles = allowedRolesForFunction.stream()
                .filter(eligibleRoles::contains)
                .collect(java.util.stream.Collectors.toSet());
        if (effectiveRoles.isEmpty()) {
            return false;
        }

        return matchesAnyStaffing(effectiveRoles, authContext.userId(), staffing);
    }

    private Optional<AuthContext> resolveAuthContext(Long businessId) {
        Long userId = resolveCurrentUserId();
        if (userId == null) {
            return Optional.empty();
        }

        Optional<String> roleCodeOpt = userBusinessQueryPort.findRoleCode(userId, businessId);
        if (roleCodeOpt.isEmpty()) {
            return Optional.empty();
        }

        String roleCode = roleCodeOpt.get();
        Role myRole = Role.fromCode(roleCode);
        if (myRole == null) {
            log.error("===> [Authz] user_business role 매핑 오류. userId={}, businessId={}, roleCode={}",
                    userId, businessId, roleCode);
            throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
        }
        return Optional.of(new AuthContext(userId, roleCode, myRole));
    }

    private Set<Role> resolveAllowedRoles(String functionCode) {
        Set<Role> result = new HashSet<>();
        for (String roleCode : functionRolePermissionQueryPort.findAccessibleRoleCodesByFunctionCode(functionCode)) {
            Role role = Role.fromCode(roleCode);
            if (role == null) {
                log.error("===> [Authz] function_role_permission role 매핑 오류. functionCode={}, roleCode={}",
                        functionCode, roleCode);
                throw new CustomApiException(BaseErrorCode.AUTHZ_FUNCTION_ROLE_INVALID);
            }
            result.add(role);
        }
        return result;
    }

    private Long resolveCurrentUserId() {
        try {
            return ContextInfoUtil.getContextMemberNoToLong();
        } catch (Exception e) {
            log.warn("===> [Authz] 컨텍스트 사용자 ID 조회 실패. message={}", e.getMessage(), e);
            return null;
        }
    }

    private boolean isPmoOrAdmin(Role role) {
        return role == Role.PMO || role == Role.ADMIN;
    }

    private boolean matchesAnyStaffing(Set<Role> effectiveRoles, Long userId, NodeMeasureStaffingProjection staffing) {
        // 기능 정책상 허용된 role 중에서, 내가 수행 가능한 role에 내 id가 있는지
        for (Role role : effectiveRoles) {
            if (matches(role, userId, staffing)) {
                return true;
            }
        }
        return false;
    }

    private boolean matches(Role role, Long userId, NodeMeasureStaffingProjection staffing) {
        return switch (role) {
            case BOARD_COACH -> userId.equals(staffing.getBoardCoachId());
            case MEASURE_OWNER -> userId.equals(staffing.getMeasureOwnerId());
            case MODULE_CONTROLLER -> userId.equals(staffing.getModuleControllerId());
            case MODULE_LEADER -> userId.equals(staffing.getModuleLeaderId());
            case PMO -> userId.equals(staffing.getPmoId());
            case ADMIN -> false;
        };
    }

    private record AuthContext(Long userId, String myRoleCode, Role myRole) {
    }
}
