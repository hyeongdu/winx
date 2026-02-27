package com.lge.winx.account.access.persistence.port;

import java.util.Optional;
import java.util.List;

public interface UserBusinessQueryPort {
    Optional<String> findRoleCode(Long userId, Long businessId);

    List<Long> findActiveBusinessIdsByUserId(Long userId);

    boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel);
}
