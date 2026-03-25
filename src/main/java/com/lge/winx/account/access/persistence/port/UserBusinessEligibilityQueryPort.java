package com.lge.winx.account.access.persistence.port;

public interface UserBusinessEligibilityQueryPort {
    boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel);
}
