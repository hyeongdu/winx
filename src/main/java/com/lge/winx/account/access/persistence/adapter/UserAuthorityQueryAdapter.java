package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.entity.UserAuthority;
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
    public List<UserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode) {
        return userAuthorityAccessRepository.findByUserCodeAndResponsibilityOptionCode(userCode, responsibilityOptionCode);
    }
}
