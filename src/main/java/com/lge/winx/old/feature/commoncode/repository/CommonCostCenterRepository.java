package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonCostCenter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommonCostCenterRepository extends JpaRepository<CommonCostCenter, Integer> {
    Optional<CommonCostCenter> findByCostCenterName(String costCenterName);
}
