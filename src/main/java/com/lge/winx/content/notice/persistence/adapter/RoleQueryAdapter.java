package com.lge.winx.content.notice.persistence.adapter;

import com.lge.winx.account.access.persistence.repository.RoleJpaRepository;
import com.lge.winx.content.notice.application.port.RoleQueryPort;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RoleQueryAdapter implements RoleQueryPort {

    private final RoleJpaRepository roleJpaRepository;

    @Override
    public Map<String, String> findRoleNamesByCodes(Set<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        return roleJpaRepository.findByCodeIn(roleCodes).stream()
                .collect(Collectors.toMap(
                        role -> role.getCode(),
                        role -> role.getName()
                ));
    }
}
