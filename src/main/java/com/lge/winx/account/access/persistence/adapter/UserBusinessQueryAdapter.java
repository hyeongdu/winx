package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.access.persistence.repository.UserBusinessRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessQueryAdapter implements UserBusinessQueryPort {

    private final UserBusinessRepository userBusinessRepository;

    @Override
    public Optional<String> findRoleCode(Long userId, Long businessId) {
        return userBusinessRepository.findRoleCodeByUserIdAndBusinessId(userId, businessId);
    }

    @Override
    public List<Long> findActiveBusinessIdsByUserId(Long userId) {
        return userBusinessRepository.findActiveBusinessIdsByUserId(userId);
    }
}
