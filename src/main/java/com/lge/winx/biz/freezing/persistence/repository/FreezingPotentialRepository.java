package com.lge.winx.biz.freezing.persistence.repository;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface FreezingPotentialRepository extends JpaRepository<FreezingPotential, Long> {

    @Query("SELECT f FROM FreezingPotential f WHERE f.isActive = true AND f.nodeBusinessId = :nodeBusinessId")
    List<FreezingPotential> findByIsActiveTrue(
            @org.springframework.data.repository.query.Param("nodeBusinessId") Long nodeBusinessId);

    @Modifying
    @Query("UPDATE FreezingPotential f SET f.isActive = false WHERE f.isActive = true AND f.nodeBusinessId = :nodeBusinessId")
    int deactivateAllActiveSettings(@org.springframework.data.repository.query.Param("nodeBusinessId") Long nodeBusinessId);

    @Query(value = "SELECT f FROM FreezingPotential f WHERE f.nodeBusinessId = :nodeBusinessId ORDER BY f.regDtm DESC", countQuery = "SELECT count(f) FROM FreezingPotential f WHERE f.nodeBusinessId = :nodeBusinessId")
    Page<FreezingPotential> findAllHistory(Pageable pageable,
            @org.springframework.data.repository.query.Param("nodeBusinessId") Long nodeBusinessId);

}
