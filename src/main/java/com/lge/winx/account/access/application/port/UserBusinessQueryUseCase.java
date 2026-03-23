package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.user.enums.Role;
import java.util.List;
import java.util.Map;

public interface UserBusinessQueryUseCase {
    boolean isSystemAdmin(Long userId);

    List<Long> getActiveBusinessIdsByUserId(Long userId);

    Map<Long, UserBusinessRoleDto> getActiveUserBusinessRoleMapByUserId(Long userId);

    List<Long> findActiveUserIdsByBusinessIdAndRoles(Long nodeBusinessId, List<Role> roles);

    List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId);
}
