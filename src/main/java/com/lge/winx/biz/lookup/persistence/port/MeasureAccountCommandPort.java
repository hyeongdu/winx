package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Measure Account 등록/수정용 Port.
 *
 * <p>sortOrder 관련 메서드 요약:
 * <ul>
 *   <li>등록 시: 새 행이 들어갈 자리를 만들기 위해 기존 행을 뒤로 민다.</li>
 *   <li>수정 시: 이동할 자리를 만들기 위해 다른 행을 뒤로 밀고, 이동 대상 행만 제외(Except)한다.</li>
 *   <li>level 1은 전체 행(기타 KPI 포함) 대상, level 2는 같은 parentCode 행만 대상.</li>
 * </ul>
 */
public interface MeasureAccountCommandPort {

    /** AC + 4자리 순차 코드 생성 (AC0001, AC0002, ...). AC0000(기타 KPI) 제외. */
    String generateNextCode();

    /**
     * level=1 행만: sortOrder >= fromInclusive 인 행(AC0000 포함)의 sortOrder를 +1.
     * 부모(level 1) 등록 시 사용. level 2 행은 영향 없음. 예: fromInclusive=2 → level 1 중 2,3,4,... 한 칸씩 뒤로.
     */
    void shiftSortOrderFromIncludingOtherKpi(int fromInclusive);

    /**
     * 같은 부모(parentCode) 안에서만 sortOrder >= fromInclusive 인 행의 sortOrder를 +1.
     * 자식(level 2) 등록 시 사용. 기타 KPI(level 1)는 parentCode가 없어 이 조건에 해당하지 않음.
     * 예: parentCode=AC0001, fromInclusive=2 → AC0001 밑 자식 중 2 이상인 것만 +1.
     */
    void shiftSortOrderFromForParent(int fromInclusive, String parentCode);

    /**
     * level=1 행만: sortOrder >= fromInclusive 이고 code != excludeCode 인 행 +1.
     * 부모(level 1) 수정 시 사용. level 2 행은 영향 없음. 이동 대상(excludeCode) 제외하고 level 1 내에서만 밀기.
     */
    void shiftSortOrderFromIncludingOtherKpiExcept(int fromInclusive, String excludeCode);

    /**
     * 같은 부모(parentCode) 안에서 sortOrder >= fromInclusive 이고 code != excludeCode 인 행만 +1.
     * 자식(level 2) 수정 시 사용. 같은 부모 밑 형제들만 밀고, 이동 대상(excludeCode)은 제외.
     */
    void shiftSortOrderFromForParentExcept(int fromInclusive, String parentCode, String excludeCode);

    MeasureAccount save(MeasureAccount entity);

    Optional<MeasureAccount> findByCode(String code);

    /** 코드 목록으로 계정 목록 조회 (시스템 예약 4개 계정의 name/name_en 중복 방지용). */
    List<MeasureAccount> findByCodeIn(List<String> codes);

    /** 시스템 예약 4개 계정(AC0001, AC0145, AC0146, AC0000)의 name/name_en을 DB에서 조회해 소문자 Set 반환. excludeCode 있으면 해당 코드 제외(수정 시 자기 자신 제외). */
    Set<String> getSystemReservedNameAndNameEnLower(String excludeCode);

    /** AC0000(기타 KPI)의 sortOrder. 없으면 null. */
    Optional<Integer> getOtherKpiSortOrder();

    /** level=1 행만 sortOrder 오름차순으로 조회(동일 시 기타 KPI 맨 뒤). 순서 재부여(1..n, 기타 KPI=n) 시 사용. */
    List<MeasureAccount> findLevel1OrderBySortOrderAscOtherKpiLast();

    /** 같은 부모(parentCode) 밑 자식만 sortOrder 오름차순. level 2 순서 재부여(1..n) 시 사용. */
    List<MeasureAccount> findChildrenByParentCodeOrderBySortOrderAsc(String parentCode);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);
}
