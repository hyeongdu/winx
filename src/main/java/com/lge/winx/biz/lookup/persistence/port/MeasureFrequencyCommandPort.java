package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import java.util.List;
import java.util.Optional;

/** Measure Frequency 등록/수정용 Port. */
public interface MeasureFrequencyCommandPort {

    /** MFQ + 2자리 순차 코드 생성 (MFQ01, MFQ02, ...) */
    String generateNextCode();

    void shiftSortOrderFrom(int fromInclusive);

    void shiftSortOrderFromExcept(int fromInclusive, String excludeCode);

    /** 전체 sortOrder 오름차순. 수정 후 1..n 재부여 시 사용. */
    List<MeasureFrequency> findAllOrderBySortOrderAsc();

    MeasureFrequency save(MeasureFrequency entity);

    Optional<MeasureFrequency> findByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);
}
