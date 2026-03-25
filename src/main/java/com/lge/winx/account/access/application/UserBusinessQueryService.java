package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessAssignmentQueryPort;
import com.lge.winx.account.user.enums.Role;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserBusinessQueryService implements UserBusinessQueryUseCase {

    private final UserBusinessAssignmentQueryPort userBusinessAssignmentQueryPort;

    @Override
    public List<Long> getActiveBusinessIdsByUserId(Long userId) {
        return userBusinessAssignmentQueryPort.findActiveBusinessIdsByUserId(userId);
    }

    @Override
    public Map<Long, UserBusinessRoleDto> getActiveUserBusinessRoleMapByUserId(Long userId) {
        if (userId == null) {
            return Map.of();
        }
        return userBusinessAssignmentQueryPort.findActiveUserBusinessRoleMapByUserId(userId);
    }

    @Override
    public List<Long> findActiveUserIdsByBusinessIdAndRoles(Long nodeBusinessId, List<Role> roles) {
        if (nodeBusinessId == null || roles == null || roles.isEmpty()) {
            return List.of();
        }

        List<String> roleCodes = roles.stream()
                .filter(Objects::nonNull)
                .map(Role::getCode)
                .distinct()
                .toList();
        if (roleCodes.isEmpty()) {
            return List.of();
        }
        return userBusinessAssignmentQueryPort.findActiveUserIdsByBusinessIdAndRoleCodes(nodeBusinessId, roleCodes);
    }

    @Override
    public List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return List.of();
        }
        return userBusinessAssignmentQueryPort.findActiveUserIdsByBusinessIdWithAssignedRole(nodeBusinessId);
    }
}
