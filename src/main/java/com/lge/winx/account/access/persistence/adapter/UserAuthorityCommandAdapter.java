package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.persistence.entity.UserAuthority;
import com.lge.winx.account.access.persistence.port.UserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.repository.UserAuthorityAccessRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserAuthorityCommandAdapter implements UserAuthorityCommandPort {

    private final UserAuthorityAccessRepository userAuthorityAccessRepository;

    @Override
    public UserAuthority save(UserAuthority entity) {
        return userAuthorityAccessRepository.save(entity);
    }
}
