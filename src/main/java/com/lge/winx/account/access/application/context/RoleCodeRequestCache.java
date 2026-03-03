package com.lge.winx.account.access.application.context;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
public class RoleCodeRequestCache {

    private final Map<Long, String> roleCodeByBusinessId = new HashMap<>();

    public Optional<String> get(Long businessId) {
        return Optional.ofNullable(roleCodeByBusinessId.get(businessId));
    }

    public void put(Long businessId, String roleCode) {
        if (businessId == null || roleCode == null) {
            return;
        }
        roleCodeByBusinessId.put(businessId, roleCode);
    }

    public void putAll(Map<Long, String> roleCodeMap) {
        if (roleCodeMap == null || roleCodeMap.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, String> entry : roleCodeMap.entrySet()) {
            put(entry.getKey(), entry.getValue());
        }
    }
}
