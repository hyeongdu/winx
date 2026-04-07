package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.common.persistence.repository.PositionJpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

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

    @Override
    public List<Position> findActiveByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        List<String> trimmed = codes.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (trimmed.isEmpty()) {
            return List.of();
        }
        return positionJpaRepository.findByCodeInAndIsActiveTrue(trimmed);
    }
}
