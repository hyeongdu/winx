package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import java.util.Optional;

/** Measure Type 등록/수정용 Port. */
public interface MeasureTypeCommandPort {

    /** MT + 4자리 순차 코드 생성 (MT0001, MT0002, ...) */
    String generateNextCode();

    /** sortOrder >= fromInclusive 인 행의 sortOrder를 1씩 증가. (등록 시 사용) */
    void shiftSortOrderFrom(int fromInclusive);

    /** sortOrder >= fromInclusive 이고 code != excludeCode 인 행의 sortOrder를 1씩 증가. (수정 시 사용) */
    void shiftSortOrderFromExcept(int fromInclusive, String excludeCode);

    /** 전체 sortOrder 오름차순. 수정 후 1..n 재부여 시 사용. */
    List<MeasureType> findAllOrderBySortOrderAsc();

    MeasureType save(MeasureType entity);

    Optional<MeasureType> findByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);
}
