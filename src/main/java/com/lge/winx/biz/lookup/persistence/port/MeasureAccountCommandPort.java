package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import java.util.Optional;

/** Measure Account 등록/수정용 Port. AC0000(기타 KPI)은 sort 밀기 제외. */
public interface MeasureAccountCommandPort {

    /** AC + 4자리 순차 코드 생성 (AC0001, AC0002, ...). AC0000 제외. */
    String generateNextCode();

    /** sortOrder >= fromInclusive 인 행(AC0000 제외)의 sortOrder를 1씩 증가. */
    void shiftSortOrderFrom(int fromInclusive);

    /** sortOrder >= fromInclusive 이고 code != excludeCode 이고 AC0000 제외인 행의 sortOrder를 1씩 증가. */
    void shiftSortOrderFromExcept(int fromInclusive, String excludeCode);

    MeasureAccount save(MeasureAccount entity);

    Optional<MeasureAccount> findByCode(String code);

    /** AC0000(기타 KPI)의 sortOrder. 없으면 null. */
    Optional<Integer> getOtherKpiSortOrder();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);
}
