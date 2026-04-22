package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityQueryPort;
import com.lge.winx.account.access.persistence.repository.UserAuthorityAccessRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SystemUserAuthorityQueryAdapter implements SystemUserAuthorityQueryPort {

    private final UserAuthorityAccessRepository userAuthorityAccessRepository;

    @Override
    public List<SystemUserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode) {
        return userAuthorityAccessRepository.findByUserCodeAndResponsibilityOptionCode(userCode, responsibilityOptionCode);
    }

    @Override
    public List<SystemUserAuthority> findByUserCode(String userCode) {
        return userAuthorityAccessRepository.findByUserCode(userCode);
    }
}
