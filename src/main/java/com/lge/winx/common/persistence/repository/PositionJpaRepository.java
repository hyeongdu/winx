package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.Position;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PositionJpaRepository extends JpaRepository<Position, String> {

    List<Position> findByIsActiveTrueOrderBySortOrderAsc();
}

