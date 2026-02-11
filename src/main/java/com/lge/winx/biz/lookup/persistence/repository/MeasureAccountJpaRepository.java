package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureAccountJpaRepository extends JpaRepository<MeasureAccount, String>, JpaSpecificationExecutor<MeasureAccount>, QuerydslPredicateExecutor<MeasureAccount> {

    List<MeasureAccount> findByIsActiveTrueOrderBySortOrderAsc();

    @Query("SELECT e FROM MeasureAccount e WHERE e.code LIKE 'AC%' AND e.code <> 'AC0000' ORDER BY e.code DESC")
    List<MeasureAccount> findTop1ByCodeLikeAcExcludeOtherKpiOrderByCodeDesc(Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);

    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.sortOrder >= :fromInclusive AND e.code <> 'AC0000'")
    void incrementSortOrderFromExcludeOtherKpi(@Param("fromInclusive") int fromInclusive);

    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.sortOrder >= :fromInclusive AND e.code <> :excludeCode AND e.code <> 'AC0000'")
    void incrementSortOrderFromExceptExcludeOtherKpi(@Param("fromInclusive") int fromInclusive, @Param("excludeCode") String excludeCode);
}
