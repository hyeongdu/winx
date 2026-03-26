package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.LGUser;

public interface LGUserCommandPort {

    LGUser save(LGUser entity);
}
