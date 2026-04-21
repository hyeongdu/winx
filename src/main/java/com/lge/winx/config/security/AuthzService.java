package com.lge.winx.config.security;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.enums.FunctionCode;
import com.lge.winx.account.access.persistence.port.FunctionRolePermissionQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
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

    private final UserBusinessRoleResolver userBusinessRoleResolver;
    // TODO: function_role_permission
    // TODO: Redis 캐시 이관 (key: functionCode, value: 접근 가능한 roleCode 집합)
    // TODO: 정책 변경 시 캐시 무효화 전략을 함께 적용.
    private final FunctionRolePermissionQueryPort functionRolePermissionQueryPort;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final BusinessCardQueryPort businessCardQueryPort;

    /**
     * 정책 1) Business 단위 기능 권한 검증.
     * <ul>
     *   <li>is_active = false → 무조건 접근 불가</li>
     *   <li>is_hidden = true  → admin만 접근 가능, 일반 사용자 차단</li>
     * </ul>
     */
    public boolean canAccessBusinessFunction(Long businessId, String functionName) {
        FunctionCode functionCode = resolveFunctionCode(functionName);
        Optional<AuthContext> authContextOpt = resolveAuthContext(businessId);
        if (authContextOpt.isEmpty()) {
            return false;
        }
        AuthContext authContext = authContextOpt.get();

        // is_active / is_hidden 상태 기반 접근 제어
        AuthzBusinessStatus status = resolveBusinessStatus(businessId);
        if (!status.isActive()) {
            log.debug("====> [Authz] 비활성 사업 접근 차단. businessId={}, userId={}",
                    businessId, authContext.userId());
            return false;
        }
        if (status.isHidden()) {
            boolean isAdmin = authContext.myRole() == Role.ADMIN;
            log.debug("====> [Authz] 숨김 사업 접근 시도. businessId={}, userId={}, isAdmin={}",
                    businessId, authContext.userId(), isAdmin);
            return isAdmin;
        }

        return functionRolePermissionQueryPort.existsAccessible(
                authContext.myRoleCode(), functionCode.getCode());
    }

    /**
     * 정책 2) Measure 단위 기능 권한 검증.
     * businessId는 파라미터로 받지 않고 measureId로 staffing 조회 시 함께 가져옵니다.
     */
    public boolean canAccessMeasureFunction(String functionName, Long measureId) {
        FunctionCode functionCode = resolveFunctionCode(functionName);

        NodeMeasureStaffingProjection staffing = nodeMeasureQueryPort.findStaffingByMeasureId(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        Long businessId = staffing.getNodeBusinessId();
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.AUTHZ_MEASURE_BUSINESS_INVALID);
        }

        Optional<AuthContext> authContextOpt = resolveAuthContext(businessId);
        if (authContextOpt.isEmpty()) {
            return false;
        }
        AuthContext authContext = authContextOpt.get();

        // is_active / is_hidden 상태 기반 접근 제어
        AuthzBusinessStatus status = resolveBusinessStatus(businessId);
        if (!status.isActive()) {
            log.debug("====> [Authz] 비활성 사업 접근 차단. businessId={}, userId={}",
                    businessId, authContext.userId());
            return false;
        }
        if (status.isHidden()) {
            boolean isAdmin = authContext.myRole() == Role.ADMIN;
            log.debug("====> [Authz] 숨김 사업 접근 시도. businessId={}, userId={}, isAdmin={}",
                    businessId, authContext.userId(), isAdmin);
            return isAdmin;
        }

        // 이 기능의 허용된 role
        Set<Role> allowedRolesForFunction = resolveAllowedRoles(functionCode);
        if (allowedRolesForFunction.isEmpty()) {
            log.error("===> [Authz] functionCode에 대한 접근 가능 role 정책이 비어있습니다. functionCode={}",
                    functionCode.getCode());
            throw new CustomApiException(BaseErrorCode.AUTHZ_FUNCTION_POLICY_MISSING);
        }

        if (isPmoOrAdmin(authContext.myRole()) && allowedRolesForFunction.contains(Role.PMO)) {
            return true;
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

    public boolean isSystemAdmin() {
        return userBusinessRoleQueryUseCase.isSystemAdmin(resolveCurrentUserId());
    }

    private Optional<AuthContext> resolveAuthContext(Long businessId) {
        Long userId = resolveCurrentUserId();
        if (userId == null) {
            return Optional.empty();
        }

        Optional<Role> myRoleOpt = userBusinessRoleResolver.findRole(userId, businessId);
        if (myRoleOpt.isEmpty()) {
            return Optional.empty();
        }

        Role myRole = myRoleOpt.get();
        return Optional.of(new AuthContext(userId, myRole.getCode(), myRole));
    }

    private Set<Role> resolveAllowedRoles(FunctionCode functionCode) {
        Set<Role> result = new HashSet<>();
        for (String roleCode :
                functionRolePermissionQueryPort.findAccessibleRoleCodesByFunctionCode(functionCode.getCode())) {
            Role role = Role.fromCode(roleCode);
            if (role == null) {
                log.error("===> [Authz] function_role_permission role 매핑 오류. functionCode={}, roleCode={}",
                        functionCode.getCode(), roleCode);
                throw new CustomApiException(BaseErrorCode.AUTHZ_FUNCTION_ROLE_INVALID);
            }
            result.add(role);
        }
        return result;
    }

    private FunctionCode resolveFunctionCode(String functionName) {
        Optional<FunctionCode> functionCodeOpt = FunctionCode.fromName(functionName);
        if (functionCodeOpt.isPresent()) {
            return functionCodeOpt.get();
        }
        log.error("===> [Authz] function enum 변환 실패. functionName={}", functionName);
        throw new CustomApiException(BaseErrorCode.AUTHZ_FUNCTION_POLICY_MISSING);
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

    /**
     * businessId로 사업의 is_active, is_hidden 상태를 조회합니다.
     * 사업이 존재하지 않는 경우 isActive=false로 처리하여 접근을 차단합니다.
     */
    private AuthzBusinessStatus resolveBusinessStatus(Long businessId) {
        return businessCardQueryPort.findBusinessById(businessId)
                .map(b -> new AuthzBusinessStatus(b.getIsActive(), b.getIsHidden()))
                .orElseGet(() -> {
                    log.warn("====> [Authz] 사업 상태 조회 실패 - 존재하지 않는 businessId. businessId={}", businessId);
                    return new AuthzBusinessStatus(false, false);
                });
    }

    private record AuthzBusinessStatus(boolean isActive, boolean isHidden) {
    }

    private record AuthContext(Long userId, String myRoleCode, Role myRole) {
    }
}
