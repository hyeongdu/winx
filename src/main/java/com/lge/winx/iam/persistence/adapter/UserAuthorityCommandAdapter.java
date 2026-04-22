package com.lge.winx.iam.persistence.adapter;

import com.lge.winx.iam.persistence.entity.UserAuthority;
import com.lge.winx.iam.persistence.port.UserAuthorityCommandPort;
import com.lge.winx.iam.persistence.repository.UserAuthorityJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserAuthorityCommandAdapter implements UserAuthorityCommandPort {

    private final UserAuthorityJpaRepository userAuthorityJpaRepository;

    @Override
    public UserAuthority save(UserAuthority entity) {
        return userAuthorityJpaRepository.save(entity);
    }
}
