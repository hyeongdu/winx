package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.UserAuthorityQueryPort;
import com.lge.winx.account.access.persistence.repository.UserAuthorityAccessRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserAuthorityQueryAdapter implements UserAuthorityQueryPort {

    private final UserAuthorityAccessRepository userAuthorityAccessRepository;

    @Override
    public List<SystemUserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode) {
        return userAuthorityAccessRepository.findByUserCodeAndResponsibilityOptionCode(userCode, responsibilityOptionCode);
    }
}
