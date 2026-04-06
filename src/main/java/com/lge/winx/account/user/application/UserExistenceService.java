package com.lge.winx.account.user.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import java.util.Optional;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserExistenceService implements UserExistenceUseCase {

    private final UserQueryPort userQueryPort;

    @Override
    public Optional<User> findById(Long id) {
        return userQueryPort.findById(id);
    }

    @Override
    public List<User> findAllById(Iterable<Long> ids) {
        return userQueryPort.findAllById(ids);
    }

    @Override
    public List<Long> findIdsByName(String name) {
        return userQueryPort.findIdsByName(name);
    }
}
