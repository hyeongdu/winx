package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.application.dto.AccessibleMenuDto;
import com.lge.winx.account.access.persistence.port.MenuAccessQueryPort;
import com.lge.winx.account.access.persistence.repository.MenuRolePermissionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MenuAccessQueryAdapter implements MenuAccessQueryPort {

    private final MenuRolePermissionRepository menuRolePermissionRepository;

    @Override
    public List<AccessibleMenuDto> findAccessibleMenusByRoleCode(String roleCode) {
        return menuRolePermissionRepository.findAccessibleMenusByRoleCode(roleCode).stream()
                .map(row -> new AccessibleMenuDto(
                        row.getCode(),
                        row.getName(),
                        row.getParentCode(),
                        row.getLevel()))
                .toList();
    }
}
