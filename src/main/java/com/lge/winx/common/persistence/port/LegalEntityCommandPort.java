package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.LegalEntity;

public interface LegalEntityCommandPort {

    LegalEntity save(LegalEntity entity);
}
