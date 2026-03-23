package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;

public interface NodeBusinessRepository extends JpaRepository<NodeBusiness, Long> {
    Optional<NodeBusiness> findByIdAndIsActiveTrue(Long id);
    Optional<NodeBusiness> findTopByCodeStartingWithOrderByCodeDesc(String prefix);
    boolean existsByNameAndIsActiveTrue(String name);
    boolean existsByNameAndIsActiveTrueAndIdNot(String name, Long id);

    List<NodeBusiness> findByIsActiveTrueOrderByNameAsc();

    List<NodeBusiness> findByIdInAndIsActiveTrueOrderByNameAsc(List<Long> ids);

    List<NodeBusiness> findByIsActiveTrueAndIsHiddenFalseOrderByNameAsc();

    List<NodeBusiness> findByIdInAndIsActiveTrueAndIsHiddenFalseOrderByNameAsc(List<Long> ids);
}
