package com.lge.winx.account.user.persistence.adapter;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserCommandPort;
import com.lge.winx.account.user.persistence.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserCommandAdapter implements UserCommandPort {

    private final UserJpaRepository userJpaRepository;

    @Override
    public User save(User entity) {
        return userJpaRepository.save(entity);
    }
}
