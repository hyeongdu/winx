package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Type 관리 페이지용 조회 UseCase. (UseCase당 메서드 1개) */
public interface MeasureTypeManagementQueryUseCase {

    Page<MeasureTypeManagementResponse> getMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable);
}
