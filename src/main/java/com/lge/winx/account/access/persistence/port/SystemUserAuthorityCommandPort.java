package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;

public interface SystemUserAuthorityCommandPort {

    SystemUserAuthority save(SystemUserAuthority entity);
}
