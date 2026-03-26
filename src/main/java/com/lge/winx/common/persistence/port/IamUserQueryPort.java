package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.IamUser;
import java.util.Optional;

public interface IamUserQueryPort {

    Optional<IamUser> findLatestBySsoId(String ssoId);
}
