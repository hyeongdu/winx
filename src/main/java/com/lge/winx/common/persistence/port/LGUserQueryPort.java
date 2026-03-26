package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.LGUser;
import java.util.Optional;

public interface LGUserQueryPort {

    Optional<LGUser> findByUserCode(String userCode);
}
