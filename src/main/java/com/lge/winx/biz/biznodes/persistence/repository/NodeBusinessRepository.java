package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;

public interface NodeBusinessRepository extends JpaRepository<NodeBusiness, Long> {
    Optional<NodeBusiness> findByIdAndIsActiveTrue(Long id);
}
