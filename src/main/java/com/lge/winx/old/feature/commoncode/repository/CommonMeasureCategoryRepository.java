package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonMeasureCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommonMeasureCategoryRepository extends JpaRepository<CommonMeasureCategory, Integer> {
    List<CommonMeasureCategory> findByUseYnTrueOrderBySortOrderAsc();
}
