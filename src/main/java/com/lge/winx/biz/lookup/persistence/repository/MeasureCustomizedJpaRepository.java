package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureCustomizedJpaRepository extends JpaRepository<MeasureCustomized, String>, JpaSpecificationExecutor<MeasureCustomized> {

    List<MeasureCustomized> findByIsActiveTrueOrderBySortOrderAsc();
}
