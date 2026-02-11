package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Account 관리 페이지용 조회 UseCase. (UseCase당 메서드 1개) */
public interface MeasureAccountManagementQueryUseCase {

    Page<MeasureAccountManagementResponse> getMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable);
}
