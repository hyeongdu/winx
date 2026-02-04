package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Lookup 테이블 관리 페이지용 조회 Port.
 * 페이지네이션·검색 조건(키워드, 활성여부) 지원. 조건 없으면 전체 조회.
 */
public interface LookUpCodeManagementQueryPort {

    List<MeasureType> findAllMeasureTypeOrderBySortOrderAsc();

    List<MeasureFrequency> findAllMeasureFrequencyOrderBySortOrderAsc();

    List<MeasureCustomized> findAllMeasureCustomizedOrderBySortOrderAsc();

    List<MeasureAccount> findAllMeasureAccountOrderBySortOrderAsc();

    List<MeasurePeriod> findAllMeasurePeriodOrderByYearAsc();

    Page<MeasureType> findMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable);

    Page<MeasureFrequency> findMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable);

    Page<MeasureCustomized> findMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable);

    Page<MeasureAccount> findMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable);

    Page<MeasurePeriod> findMeasurePeriodForManagement(ManagementListFilter filter, Pageable pageable);
}
