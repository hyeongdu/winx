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

    List<MeasureAccount> findByIsActiveFalseOrderBySortOrderAsc();

    /** name_en으로 계정 1건 조회 (Mass Upload Account2 매칭용). 대소문자 무시. */
    java.util.Optional<MeasureAccount> findFirstByNameEnIgnoreCase(String nameEn);

    @Query("SELECT e FROM MeasureAccount e WHERE e.code LIKE 'AC%' AND e.code <> 'AC0000' ORDER BY e.code DESC")
    List<MeasureAccount> findTop1ByCodeLikeAcExcludeOtherKpiOrderByCodeDesc(Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);

    /** level=1 행들만: Not Applicable(AC0001) 맨 앞, 그 다음 sortOrder 오름차순, 기타 KPI(AC0000) 맨 뒤. level 1 순서 재부여(1..n) 시 사용. */
    @Query("SELECT e FROM MeasureAccount e WHERE e.level = 1 ORDER BY CASE WHEN e.code = 'AC0001' THEN 0 ELSE 1 END ASC, e.sortOrder ASC, CASE WHEN e.code = 'AC0000' THEN 1 ELSE 0 END ASC")
    List<MeasureAccount> findLevel1OrderBySortOrderAscOtherKpiLast();

    /** 같은 부모(parentCode) 밑 자식(level 2)만 sortOrder 오름차순. level 2 순서 재부여(1..n) 시 사용. */
    @Query("SELECT e FROM MeasureAccount e WHERE e.parentCode = :parentCode ORDER BY e.sortOrder ASC")
    List<MeasureAccount> findChildrenByParentCodeOrderBySortOrderAsc(@Param("parentCode") String parentCode);

    /** level=1 행만: sortOrder >= fromInclusive 인 행(AC0000 포함) sortOrder +1. 부모(level 1) 등록 시 사용. */
    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.level = 1 AND e.sortOrder >= :fromInclusive")
    void incrementSortOrderFrom(@Param("fromInclusive") int fromInclusive);

    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.sortOrder >= :fromInclusive AND e.code <> 'AC0000'")
    void incrementSortOrderFromExcludeOtherKpi(@Param("fromInclusive") int fromInclusive);

    /** 같은 부모(parentCode) 안에서 sortOrder >= fromInclusive 인 행만 +1. 자식(level 2) 등록 시 형제들만 밀 때 사용. 기타 KPI(level 1)는 영향 없음. */
    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.parentCode = :parentCode AND e.sortOrder >= :fromInclusive")
    void incrementSortOrderFromForParent(@Param("fromInclusive") int fromInclusive, @Param("parentCode") String parentCode);

    /** level=1 행만: sortOrder >= fromInclusive 이고 code != excludeCode 인 행 +1. 부모(level 1) 수정 시 level 1 내에서만 밀기. */
    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.level = 1 AND e.sortOrder >= :fromInclusive AND e.code <> :excludeCode")
    void incrementSortOrderFromExcept(@Param("fromInclusive") int fromInclusive, @Param("excludeCode") String excludeCode);

    /** 같은 부모(parentCode) 안에서 sortOrder >= fromInclusive 이고 code != excludeCode 인 행만 +1. 자식(level 2) 수정 시 형제만 밀기, 이동 대상 행 제외. */
    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.parentCode = :parentCode AND e.sortOrder >= :fromInclusive AND e.code <> :excludeCode")
    void incrementSortOrderFromForParentExcept(@Param("fromInclusive") int fromInclusive, @Param("parentCode") String parentCode, @Param("excludeCode") String excludeCode);

    @Modifying
    @Query("UPDATE MeasureAccount e SET e.sortOrder = e.sortOrder + 1 WHERE e.sortOrder >= :fromInclusive AND e.code <> :excludeCode AND e.code <> 'AC0000'")
    void incrementSortOrderFromExceptExcludeOtherKpi(@Param("fromInclusive") int fromInclusive, @Param("excludeCode") String excludeCode);
}
