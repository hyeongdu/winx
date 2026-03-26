package com.lge.winx.account.user.persistence.port;

import com.lge.winx.account.user.persistence.entity.User;

public interface UserCommandPort {

    User save(User entity);
}
