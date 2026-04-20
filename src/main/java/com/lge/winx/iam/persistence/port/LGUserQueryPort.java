package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.LGUser;
import java.util.Optional;

public interface LGUserQueryPort {

    Optional<LGUser> findByUserCode(String userCode);
}
