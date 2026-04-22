package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.UserAuthority;

public interface UserAuthorityCommandPort {

    UserAuthority save(UserAuthority entity);
}
