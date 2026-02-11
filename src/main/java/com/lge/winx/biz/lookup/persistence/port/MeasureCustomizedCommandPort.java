package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import java.util.Optional;

/** Measure Customized 등록/수정용 Port. */
public interface MeasureCustomizedCommandPort {

    /** MCZ + 2자리 순차 코드 생성 (MCZ01, MCZ02, ...) */
    String generateNextCode();

    void shiftSortOrderFrom(int fromInclusive);

    void shiftSortOrderFromExcept(int fromInclusive, String excludeCode);

    MeasureCustomized save(MeasureCustomized entity);

    Optional<MeasureCustomized> findByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);
}
