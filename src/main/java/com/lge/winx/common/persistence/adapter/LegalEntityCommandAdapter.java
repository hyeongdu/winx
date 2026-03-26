package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.LegalEntityCommandPort;
import com.lge.winx.common.persistence.repository.LegalEntityJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LegalEntityCommandAdapter implements LegalEntityCommandPort {

    private final LegalEntityJpaRepository legalEntityJpaRepository;

    @Override
    public LegalEntity save(LegalEntity entity) {
        return legalEntityJpaRepository.save(entity);
    }
}
