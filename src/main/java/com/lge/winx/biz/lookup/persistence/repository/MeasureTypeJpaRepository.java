package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureTypeJpaRepository extends JpaRepository<MeasureType, String>, JpaSpecificationExecutor<MeasureType> {

    List<MeasureType> findByIsActiveTrueOrderBySortOrderAsc();
}
