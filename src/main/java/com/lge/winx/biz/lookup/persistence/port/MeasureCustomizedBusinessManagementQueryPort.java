package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Customized 사업별 관리 페이지용 조회 Port. (포트당 메서드 1개) */
public interface MeasureCustomizedBusinessManagementQueryPort {

    Page<MeasureCustomized> findMeasureCustomizedForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable);
}
