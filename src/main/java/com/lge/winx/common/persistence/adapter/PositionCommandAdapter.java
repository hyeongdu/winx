package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionCommandPort;
import com.lge.winx.common.persistence.repository.PositionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PositionCommandAdapter implements PositionCommandPort {

    private final PositionJpaRepository positionJpaRepository;

    @Override
    public Position save(Position entity) {
        return positionJpaRepository.save(entity);
    }
}
