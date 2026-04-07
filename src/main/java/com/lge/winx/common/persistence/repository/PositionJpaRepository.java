package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.Position;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PositionJpaRepository extends JpaRepository<Position, String> {

    List<Position> findByIsActiveTrueOrderBySortOrderAsc();

    List<Position> findByCodeInAndIsActiveTrue(Collection<String> codes);

    Optional<Position> findFirstByName(String name);

    Optional<Position> findTopByCodeStartingWithOrderByCodeDesc(String prefix);
}

