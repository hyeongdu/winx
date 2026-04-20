package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.LGUser;

public interface LGUserCommandPort {

    LGUser save(LGUser entity);
}
