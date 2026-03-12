package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Customized 사업별 관리 페이지용 조회 UseCase. (UseCase당 메서드 1개) */
public interface MeasureCustomizedBusinessManagementQueryUseCase {

    Page<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable);
}
