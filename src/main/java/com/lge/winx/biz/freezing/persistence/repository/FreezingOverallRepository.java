package com.lge.winx.biz.freezing.persistence.repository;

import com.lge.winx.biz.freezing.persistence.entity.FreezingOverall;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface FreezingOverallRepository extends JpaRepository<FreezingOverall, Long> {

    Page<FreezingOverall> findAllByNodeBusinessIdOrderByIdDesc(Long nodeBusinessId, Pageable pageable);

    Optional<FreezingOverall> findTopByNodeBusinessIdOrderByIdDesc(Long nodeBusinessId);

    @Query("SELECT f FROM FreezingOverall f WHERE f.nodeBusinessId = :businessId AND f.isActive = true AND f.isPaused = false AND f.startDate <= :now AND f.endDate >= :now")
    Optional<FreezingOverall> findActiveFreezingOverall(@Param("businessId") Long businessId, @Param("now") LocalDateTime now);
}
