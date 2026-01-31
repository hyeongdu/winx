package com.lge.winx.account.access.persistence.port;

import java.util.Optional;

public interface UserBusinessQueryPort {
    Optional<String> findRoleCode(Long userId, Long businessId);
}
