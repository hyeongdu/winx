package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Customized 관리 페이지용 조회 UseCase. (UseCase당 메서드 1개) */
public interface MeasureCustomizedManagementQueryUseCase {

    Page<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable);
}
