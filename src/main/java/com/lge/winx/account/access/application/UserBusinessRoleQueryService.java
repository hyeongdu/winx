package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessEligibilityQueryPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserBusinessRoleQueryService implements UserBusinessRoleQueryUseCase {

    private final UserBusinessQueryPort userBusinessQueryPort;
    private final UserBusinessEligibilityQueryPort userBusinessEligibilityQueryPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public Optional<String> findRoleCode(Long userId, Long businessId) {
        return userBusinessRoleResolver.findRoleCode(userId, businessId);
    }

    @Override
    public boolean isSystemAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        return userBusinessQueryPort.isSystemAdmin(userId);
    }

    @Override
    public boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel) {
        return userBusinessEligibilityQueryPort.isEligibleForStaffing(userId, businessId, minRoleLevel);
    }
}
