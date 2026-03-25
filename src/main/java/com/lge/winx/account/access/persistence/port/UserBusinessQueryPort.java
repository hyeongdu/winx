package com.lge.winx.account.access.persistence.port;

import java.util.Map;
import java.util.Optional;

public interface UserBusinessQueryPort {
    Optional<String> findRoleCode(Long userId, Long businessId);

    boolean isSystemAdmin(Long userId);

    Map<Long, String> findActiveRoleCodeMapByUserId(Long userId);
}
