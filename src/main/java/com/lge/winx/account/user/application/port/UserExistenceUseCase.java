package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.Optional;
import java.util.List;

public interface UserExistenceUseCase {
    Optional<User> findById(Long id);

    List<User> findAllById(Iterable<Long> ids);
}
