package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureTypeJpaRepository extends JpaRepository<MeasureType, String>, JpaSpecificationExecutor<MeasureType>, QuerydslPredicateExecutor<MeasureType> {

    List<MeasureType> findByIsActiveTrueOrderBySortOrderAsc();

    Optional<MeasureType> findFirstByCodeStartingWithOrderByCodeDesc(String prefix);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);

    @Modifying
    @Query("UPDATE MeasureType e SET e.sortOrder = e.sortOrder + 1 WHERE e.sortOrder >= :fromInclusive")
    void incrementSortOrderFrom(@Param("fromInclusive") int fromInclusive);

    @Modifying
    @Query("UPDATE MeasureType e SET e.sortOrder = e.sortOrder + 1 WHERE e.sortOrder >= :fromInclusive AND e.code <> :excludeCode")
    void incrementSortOrderFromExcept(@Param("fromInclusive") int fromInclusive, @Param("excludeCode") String excludeCode);
}
