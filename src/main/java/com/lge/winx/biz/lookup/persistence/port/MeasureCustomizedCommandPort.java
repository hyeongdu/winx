package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import java.util.List;
import java.util.Optional;

/** Measure Customized 등록/수정용 Port. */
public interface MeasureCustomizedCommandPort {

    /** MCZ + 2자리 순차 코드 생성 (MCZ01, MCZ02, ...) */
    String generateNextCode();

    void shiftSortOrderFrom(int fromInclusive);

    void shiftSortOrderFromExcept(int fromInclusive, String excludeCode);

    /** 전체 sortOrder 오름차순. 수정 후 1..n 재부여 시 사용. */
    List<MeasureCustomized> findAllOrderBySortOrderAsc();

    MeasureCustomized save(MeasureCustomized entity);

    Optional<MeasureCustomized> findByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndCodeNot(String name, String code);
}
