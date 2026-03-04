package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.context.RoleCodeRequestCache;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserBusinessRoleResolver {

    private final UserBusinessQueryPort userBusinessQueryPort;
    private final RoleCodeRequestCache roleCodeRequestCache;

    /**
     * 단건 roleCode 조회.
     * 요청 캐시에서 먼저 조회하고, 없으면 DB에서 조회한 뒤 캐시에 저장합니다.
     */
    public Optional<String> findRoleCode(Long userId, Long businessId) {
        if (userId == null || businessId == null) {
            return Optional.empty();
        }

        Optional<String> cachedRoleCode = findCachedRoleCode(businessId);
        if (cachedRoleCode.isPresent()) {
            return cachedRoleCode;
        }

        Optional<String> roleCode = userBusinessQueryPort.findRoleCode(userId, businessId);
        roleCode.ifPresent(code -> cacheRoleCode(businessId, code));
        return roleCode;
    }

    /**
     * 단건 roleCode 필수 조회.
     * roleCode가 없으면 ACCESS_DENIED 예외를 발생시킵니다.
     */
    public String getRoleCodeOrThrow(Long userId, Long businessId) {
        return findRoleCode(userId, businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ACCESS_DENIED));
    }

    /**
     * 단건 Role(enum) 조회.
     * roleCode를 조회한 뒤 Role로 변환하며, code 매핑 실패 시 정책 데이터 오류 예외를 발생시킵니다.
     */
    public Optional<Role> findRole(Long userId, Long businessId) {
        Optional<String> roleCodeOpt = findRoleCode(userId, businessId);
        if (roleCodeOpt.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toRoleOrThrow(userId, businessId, roleCodeOpt.get()));
    }

    /**
     * 단건 Role(enum) 필수 조회.
     * roleCode가 없으면 ACCESS_DENIED 예외를, code 매핑 실패 시 정책 데이터 오류 예외를 발생시킵니다.
     */
    public Role getRoleOrThrow(Long userId, Long businessId) {
        return findRole(userId, businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ACCESS_DENIED));
    }

    /**
     * 해당 사업에서 사용자가 PMO 또는 Admin인지 여부를 반환.
     *
     * @param userId    사용자 ID (null이면 false)
     * @param businessId 사업 ID (null이면 false)
     * @return PMO 또는 Admin이면 true, 그 외(역할 없음 포함) false
     */
    public boolean isPmoOrAdmin(Long userId, Long businessId) {
        if (userId == null || businessId == null) {
            return false;
        }
        return findRole(userId, businessId)
                .map(r -> r == Role.PMO || r == Role.ADMIN)
                .orElse(false);
    }

    /**
     * 사용자 기준 전체 business-roleCode 배치 조회.
     * 조회 결과는 요청 캐시에 일괄 반영합니다.
     */
    public Map<Long, String> findRoleCodeMapByUser(Long userId) {
        if (userId == null) {
            return Map.of();
        }
        Map<Long, String> roleCodeMap = userBusinessQueryPort.findActiveRoleCodeMapByUserId(userId);
        cacheRoleCodeMap(roleCodeMap);
        return new LinkedHashMap<>(roleCodeMap);
    }

    /**
     * 사용자 기준 전체 business-Role(enum) 배치 조회.
     * code 매핑 실패가 하나라도 있으면 정책 데이터 오류 예외를 발생시킵니다.
     */
    public Map<Long, Role> findRoleMapByUser(Long userId) {
        Map<Long, String> roleCodeMap = findRoleCodeMapByUser(userId);
        if (roleCodeMap.isEmpty()) {
            return Map.of();
        }

        Map<Long, Role> roleMap = new LinkedHashMap<>();
        for (Map.Entry<Long, String> entry : roleCodeMap.entrySet()) {
            Long businessId = entry.getKey();
            String roleCode = entry.getValue();
            roleMap.put(businessId, toRoleOrThrow(userId, businessId, roleCode));
        }
        return roleMap;
    }

    private Optional<String> findCachedRoleCode(Long businessId) {
        try {
            return roleCodeRequestCache.get(businessId);
        } catch (IllegalStateException e) {
            // Request scope가 없는 실행 환경(일부 테스트/비웹)에서는 캐시를 건너뜁니다.
            return Optional.empty();
        }
    }

    private void cacheRoleCode(Long businessId, String roleCode) {
        try {
            roleCodeRequestCache.put(businessId, roleCode);
        } catch (IllegalStateException ignored) {
            // Request scope가 없는 실행 환경(일부 테스트/비웹)에서는 캐시를 건너뜁니다.
        }
    }

    private void cacheRoleCodeMap(Map<Long, String> roleCodeMap) {
        try {
            roleCodeRequestCache.putAll(roleCodeMap);
        } catch (IllegalStateException ignored) {
            // Request scope가 없는 실행 환경(일부 테스트/비웹)에서는 캐시를 건너뜁니다.
        }
    }

    private Role toRoleOrThrow(Long userId, Long businessId, String roleCode) {
        Role role = Role.fromCode(roleCode);
        if (role != null) {
            return role;
        }
        log.error("===> [UserBusinessRoleResolver] user_business role 매핑 오류. userId={}, businessId={}, roleCode={}",
                userId, businessId, roleCode);
        throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
    }
}

