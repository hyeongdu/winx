package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.Optional;

public interface UserExistenceUseCase {
    Optional<User> findById(Long id);
}
