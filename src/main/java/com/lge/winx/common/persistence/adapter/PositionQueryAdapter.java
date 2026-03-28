package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.common.persistence.repository.PositionJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PositionQueryAdapter implements PositionQueryPort {

    private final PositionJpaRepository positionJpaRepository;

    @Override
    public Optional<Position> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return positionJpaRepository.findFirstByName(name.trim());
    }

    @Override
    public Optional<Position> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return positionJpaRepository.findById(code.trim());
    }

    @Override
    public Optional<Position> findTopByCodePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return Optional.empty();
        }
        return positionJpaRepository.findTopByCodeStartingWithOrderByCodeDesc(prefix.trim());
    }
}
