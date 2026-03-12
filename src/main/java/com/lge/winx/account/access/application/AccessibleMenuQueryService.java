package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.AccessibleMenuDto;
import com.lge.winx.account.access.application.dto.AccessibleMenuTreeDto;
import com.lge.winx.account.access.application.port.AccessibleMenuQueryUseCase;
import com.lge.winx.account.access.persistence.port.MenuAccessQueryPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccessibleMenuQueryService implements AccessibleMenuQueryUseCase {

    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final MenuAccessQueryPort menuAccessQueryPort;

    @Override
    public List<AccessibleMenuTreeDto> getAccessibleMenuTree(Long userId, Long businessId) {
        String roleCode = userBusinessRoleResolver.getRoleCodeOrThrow(userId, businessId);
        List<AccessibleMenuDto> menus = menuAccessQueryPort.findAccessibleMenusByRoleCode(roleCode);
        return buildMenuTree(menus);
    }

    private List<AccessibleMenuTreeDto> buildMenuTree(List<AccessibleMenuDto> menus) {
        Map<String, AccessibleMenuTreeDto> byCode = new LinkedHashMap<>();
        for (AccessibleMenuDto dto : menus) {
            byCode.put(dto.getCode(), new AccessibleMenuTreeDto(
                    dto.getCode(),
                    dto.getName(),
                    dto.getParentCode(),
                    dto.getLevel()));
        }

        List<AccessibleMenuTreeDto> roots = new ArrayList<>();
        for (AccessibleMenuDto dto : menus) {
            AccessibleMenuTreeDto current = byCode.get(dto.getCode());
            String parentCode = dto.getParentCode();
            if (parentCode != null && !parentCode.isBlank() && byCode.containsKey(parentCode)) {
                byCode.get(parentCode).getChildren().add(current);
                continue;
            }
            roots.add(current);
        }
        return roots;
    }
}
