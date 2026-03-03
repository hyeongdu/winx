package com.lge.winx.account.access.persistence.port;

import java.util.Optional;
import java.util.List;
import java.util.Map;

public interface UserBusinessQueryPort {
    Optional<String> findRoleCode(Long userId, Long businessId);

    Map<Long, String> findActiveRoleCodeMapByUserId(Long userId);

    List<Long> findActiveBusinessIdsByUserId(Long userId);

    List<Long> findActiveUserIdsByBusinessIdAndRoleCodes(Long nodeBusinessId, List<String> roleCodes);

    List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId);

    boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel);
}
