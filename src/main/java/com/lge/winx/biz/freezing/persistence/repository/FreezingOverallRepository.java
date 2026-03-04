package com.lge.winx.biz.freezing.persistence.repository;

import com.lge.winx.biz.freezing.persistence.entity.FreezingOverall;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FreezingOverallRepository extends JpaRepository<FreezingOverall, Long> {

    Page<FreezingOverall> findAllByNodeBusinessIdOrderByIdDesc(Long nodeBusinessId, Pageable pageable);

    Optional<FreezingOverall> findTopByNodeBusinessIdOrderByIdDesc(Long nodeBusinessId);
}
