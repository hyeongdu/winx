package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonPotentialCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommonPotentialCategoryRepository extends JpaRepository<CommonPotentialCategory, Integer> {
    
    /**
     * 최상위 항목만 조회 (parent_category_id가 NULL인 항목)
     */
    @Query("SELECT c FROM CommonPotentialCategory c WHERE c.parentCategory IS NULL ORDER BY c.sortOrder ASC")
    List<CommonPotentialCategory> findTopLevelCategories();
    
    /**
     * 전체 항목 조회 (계층 구조 포함, useYn = true인 항목만)
     */
    @Query("SELECT c FROM CommonPotentialCategory c LEFT JOIN FETCH c.parentCategory WHERE c.useYn = true ORDER BY COALESCE(c.parentCategory.id, 0), c.sortOrder ASC")
    List<CommonPotentialCategory> findAllActiveCategories();
}
