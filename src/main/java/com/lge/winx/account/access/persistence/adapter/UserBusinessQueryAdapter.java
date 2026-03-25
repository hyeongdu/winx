package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.access.persistence.port.UserBusinessAssignmentQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessEligibilityQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.access.persistence.query.UserBusinessEligibilityQuerydslRepository;
import com.lge.winx.account.access.persistence.repository.projection.UserBusinessRoleCodeProjection;
import com.lge.winx.account.access.persistence.repository.UserAuthorityAccessRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@Slf4j
public class UserBusinessQueryAdapter
        implements UserBusinessQueryPort, UserBusinessAssignmentQueryPort, UserBusinessEligibilityQueryPort {

    private static final String SYSTEM_ADMIN_ROLE_CODE = "06";

    private final UserAuthorityAccessRepository userAuthorityAccessRepository;
    private final UserBusinessEligibilityQuerydslRepository userBusinessEligibilityQuerydslRepository;

    /*
     * roleCode 조회 -> system admin 조회 (fallback)
     */
    @Override
    public Optional<String> findRoleCode(Long userId, Long businessId) {
        List<String> roleCodes = userAuthorityAccessRepository.findActiveRoleCodesByUserIdAndBusinessId(userId, businessId);
        Optional<String> resolvedRoleCode = resolveSingleRoleCode(userId, businessId, roleCodes);
        if (resolvedRoleCode.isPresent()) {
            return resolvedRoleCode;
        }
        if (isSystemAdmin(userId)) {
            log.debug("===> [UserBusinessQueryAdapter] business role not found. fallback to system admin. userId={}, businessId={}",
                    userId, businessId);
            return Optional.of(SYSTEM_ADMIN_ROLE_CODE);
        }
        log.debug("===> [UserBusinessQueryAdapter] role not found. check user(id/userCode/isActive), business(id/code/isActive), USER_AUTHORITY(userCode/responsibilityOptionCode/responsibilityCode/useFlag), AUTHORITY(responsibilityCode/roleCode/useFlag). userId={}, businessId={}",
                userId, businessId);
        return Optional.empty();
    }

    @Override
    public boolean isSystemAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        boolean systemAdmin = userAuthorityAccessRepository.existsSystemAdminByUserId(userId);
        if (!systemAdmin) {
            log.debug("===> [UserBusinessQueryAdapter] system admin not found. check USER_AUTHORITY(responsibilityOptionCode='S0000', useFlag='Y') and AUTHORITY(roleCode='06', useFlag='Y'). userId={}",
                    userId);
        }
        return systemAdmin;
    }

    /*
     * user-business role map / business 목록 조회
     */
    @Override
    public Map<Long, String> findActiveRoleCodeMapByUserId(Long userId) {
        Map<Long, String> result = new LinkedHashMap<>();
        for (UserBusinessRoleCodeProjection row : userAuthorityAccessRepository.findActiveRoleCodesByUserId(userId)) {
            if (row.getNodeBusinessId() == null || row.getRoleCode() == null) {
                continue;
            }
            putUniqueRoleCode(result, userId, row.getNodeBusinessId(), row.getRoleCode());
        }
        return result;
    }

    @Override
    public Map<Long, UserBusinessRoleDto> findActiveUserBusinessRoleMapByUserId(Long userId) {
        Map<Long, UserBusinessRoleDto> result = new LinkedHashMap<>();
        Map<Long, String> roleCodeMap = new LinkedHashMap<>();
        for (UserBusinessRoleCodeProjection row : userAuthorityAccessRepository.findActiveRoleCodesByUserId(userId)) {
            if (row.getNodeBusinessId() == null || row.getRoleCode() == null) {
                continue;
            }
            putUniqueRoleCode(roleCodeMap, userId, row.getNodeBusinessId(), row.getRoleCode());
        }
        for (Map.Entry<Long, String> entry : roleCodeMap.entrySet()) {
            result.put(entry.getKey(), new UserBusinessRoleDto(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    @Override
    public List<Long> findActiveBusinessIdsByUserId(Long userId) {
        return userAuthorityAccessRepository.findActiveBusinessIdsByUserId(userId);
    }

    /*
     * business별 사용자 조회
     */
    @Override
    public List<Long> findActiveUserIdsByBusinessIdAndRoleCodes(Long nodeBusinessId, List<String> roleCodes) {
        return userAuthorityAccessRepository.findActiveUserIdsByBusinessIdAndRoleCodes(nodeBusinessId, roleCodes);
    }

    @Override
    public List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId) {
        return userAuthorityAccessRepository.findActiveUserIdsByBusinessIdWithAssignedRole(nodeBusinessId);
    }

    /*
     * staffing eligibility 조회
     */
    @Override
    public boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel) {
        return userBusinessEligibilityQuerydslRepository
                .existsEligibleStaffingUser(userId, businessId, minRoleLevel);
    }

    private Optional<String> resolveSingleRoleCode(Long userId, Long businessId, List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return Optional.empty();
        }

        String resolved = null;
        for (String roleCode : roleCodes) {
            if (roleCode == null || roleCode.isBlank()) {
                continue;
            }
            if (resolved == null) {
                resolved = roleCode;
                continue;
            }
            if (!resolved.equals(roleCode)) {
                log.error("===> [UserBusinessQueryAdapter] active role data conflict. userId={}, businessId={}, roleCodes={}",
                        userId, businessId, roleCodes);
                throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
            }
        }

        return Optional.ofNullable(resolved);
    }

    private String putUniqueRoleCode(Map<Long, String> target, Long userId, Long businessId, String roleCode) {
        String existing = target.get(businessId);
        if (existing == null) {
            target.put(businessId, roleCode);
            return roleCode;
        }
        if (existing.equals(roleCode)) {
            return existing;
        }
        log.error("===> [UserBusinessQueryAdapter] active role data conflict. userId={}, businessId={}, roleCodes=[{}, {}]",
                userId, businessId, existing, roleCode);
        throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
    }
}
