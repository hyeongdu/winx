package com.lge.winx.account.access.application.port;

import com.lge.winx.account.user.enums.Role;
import java.util.List;

public interface UserBusinessQueryUseCase {
    List<Long> getActiveBusinessIdsByUserId(Long userId);

    List<Long> findActiveUserIdsByBusinessIdAndRoles(Long nodeBusinessId, List<Role> roles);

    List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId);
}
