package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.access.persistence.query.UserBusinessEligibilityQuerydslRepository;
import com.lge.winx.account.access.persistence.repository.UserBusinessRepository;
import com.lge.winx.account.access.persistence.repository.projection.UserBusinessRoleCodeProjection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    public Map<Long, String> findActiveRoleCodeMapByUserId(Long userId) {
        Map<Long, String> result = new LinkedHashMap<>();
        for (UserBusinessRoleCodeProjection row : userBusinessRepository.findActiveRoleCodesByUserId(userId)) {
            if (row.getNodeBusinessId() == null || row.getRoleCode() == null) {
                continue;
            }
            result.put(row.getNodeBusinessId(), row.getRoleCode());
        }
        return result;
    }

    @Override
    public Map<Long, UserBusinessRoleDto> findActiveUserBusinessRoleMapByUserId(Long userId) {
        Map<Long, UserBusinessRoleDto> result = new LinkedHashMap<>();
        for (UserBusinessRoleCodeProjection row : userBusinessRepository.findActiveRoleCodesByUserId(userId)) {
            if (row.getNodeBusinessId() == null) {
                continue;
            }
            result.put(row.getNodeBusinessId(),
                    new UserBusinessRoleDto(row.getNodeBusinessId(), row.getRoleCode()));
        }
        return result;
    }

    @Override
    public List<Long> findActiveBusinessIdsByUserId(Long userId) {
        return userBusinessRepository.findActiveBusinessIdsByUserId(userId);
    }

    @Override
    public List<Long> findActiveUserIdsByBusinessIdAndRoleCodes(Long nodeBusinessId, List<String> roleCodes) {
        return userBusinessRepository.findActiveUserIdsByBusinessIdAndRoleCodes(nodeBusinessId, roleCodes);
    }

    @Override
    public List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId) {
        return userBusinessRepository.findActiveUserIdsByBusinessIdWithAssignedRole(nodeBusinessId);
    }

    @Override
    public boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel) {
        return userBusinessEligibilityQuerydslRepository
                .existsEligibleStaffingUser(userId, businessId, minRoleLevel);
    }
}
