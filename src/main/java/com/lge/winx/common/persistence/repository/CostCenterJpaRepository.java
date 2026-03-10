package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.CostCenter;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CostCenterJpaRepository extends JpaRepository<CostCenter, String> {

    List<CostCenter> findByIsActiveTrueOrderBySortOrderAsc();

    List<CostCenter> findByCodeIn(List<String> codes);

    Optional<CostCenter> findFirstByNameEnIgnoreCase(String nameEn);
}
