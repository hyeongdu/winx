package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import java.util.List;
import java.util.Map;

public interface UserBusinessAssignmentQueryPort {
    Map<Long, UserBusinessRoleDto> findActiveUserBusinessRoleMapByUserId(Long userId);

    List<Long> findActiveBusinessIdsByUserId(Long userId);

    List<Long> findActiveUserIdsByBusinessIdAndRoleCodes(Long nodeBusinessId, List<String> roleCodes);

    List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(Long nodeBusinessId);
}
