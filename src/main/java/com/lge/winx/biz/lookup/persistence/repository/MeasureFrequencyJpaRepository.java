package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureFrequencyJpaRepository extends JpaRepository<MeasureFrequency, String>, JpaSpecificationExecutor<MeasureFrequency> {

    List<MeasureFrequency> findByIsActiveTrueOrderBySortOrderAsc();
}
