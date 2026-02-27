package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.access.persistence.query.UserBusinessEligibilityQuerydslRepository;
import com.lge.winx.account.access.persistence.repository.UserBusinessRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessQueryAdapter implements UserBusinessQueryPort {

    private final UserBusinessRepository userBusinessRepository;
    private final UserBusinessEligibilityQuerydslRepository userBusinessEligibilityQuerydslRepository;

    @Override
    public Optional<String> findRoleCode(Long userId, Long businessId) {
        return userBusinessRepository.findRoleCodeByUserIdAndBusinessId(userId, businessId);
    }

    @Override
    public List<Long> findActiveBusinessIdsByUserId(Long userId) {
        return userBusinessRepository.findActiveBusinessIdsByUserId(userId);
    }

    @Override
    public boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel) {
        return userBusinessEligibilityQuerydslRepository
                .existsEligibleStaffingUser(userId, businessId, minRoleLevel);
    }
}
