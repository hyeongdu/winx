package com.lge.winx.account.user.persistence.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.List;
import java.util.Optional;

public interface UserQueryPort {
    Optional<User> findById(Long id);

    List<User> findAllById(Iterable<Long> ids);
}
