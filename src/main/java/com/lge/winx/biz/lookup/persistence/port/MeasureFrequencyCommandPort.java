package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import java.util.Optional;

/** Measure Frequency 등록/수정용 Port. */
public interface MeasureFrequencyCommandPort {

    /** MFQ + 2자리 순차 코드 생성 (MFQ01, MFQ02, ...) */
    String generateNextCode();

    void shiftSortOrderFrom(int fromInclusive);

    void shiftSortOrderFromExcept(int fromInclusive, String excludeCode);

    MeasureFrequency save(MeasureFrequency entity);

    Optional<MeasureFrequency> findByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);

    boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code);
}
