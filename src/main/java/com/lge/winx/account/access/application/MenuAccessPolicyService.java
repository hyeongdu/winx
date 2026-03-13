package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.port.MenuAccessPolicyUseCase;
import com.lge.winx.account.access.persistence.repository.MenuRolePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MenuAccessPolicyService implements MenuAccessPolicyUseCase {

    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final MenuRolePermissionRepository menuRolePermissionRepository;

    @Override
    public boolean isAccessibleMenu(Long userId, Long businessId, String menuCode) {
        String roleCode = userBusinessRoleResolver.getRoleCodeOrThrow(userId, businessId);
        return menuRolePermissionRepository.existsAccessibleActiveMenu(roleCode, menuCode);
    }
}
