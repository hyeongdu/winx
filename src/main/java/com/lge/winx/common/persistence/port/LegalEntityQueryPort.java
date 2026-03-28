package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.LegalEntity;
import java.util.Optional;

public interface LegalEntityQueryPort {

    Optional<LegalEntity> findByName(String name);

    Optional<LegalEntity> findByCode(String code);

    Optional<LegalEntity> findTopByCodePrefix(String prefix);
}
