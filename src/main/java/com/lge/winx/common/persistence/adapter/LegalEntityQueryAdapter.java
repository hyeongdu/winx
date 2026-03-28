package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.common.persistence.repository.LegalEntityJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LegalEntityQueryAdapter implements LegalEntityQueryPort {

    private final LegalEntityJpaRepository legalEntityJpaRepository;

    @Override
    public Optional<LegalEntity> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return legalEntityJpaRepository.findFirstByName(name.trim());
    }

    @Override
    public Optional<LegalEntity> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return legalEntityJpaRepository.findById(code.trim());
    }

    @Override
    public Optional<LegalEntity> findTopByCodePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return Optional.empty();
        }
        return legalEntityJpaRepository.findTopByCodeStartingWithOrderByCodeDesc(prefix.trim());
    }
}
