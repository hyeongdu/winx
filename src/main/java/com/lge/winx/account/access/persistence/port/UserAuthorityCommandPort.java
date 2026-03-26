package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.persistence.entity.UserAuthority;

public interface UserAuthorityCommandPort {

    UserAuthority save(UserAuthority entity);
}
