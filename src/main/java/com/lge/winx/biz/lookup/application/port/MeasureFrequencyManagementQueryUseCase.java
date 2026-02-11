package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Frequency 관리 페이지용 조회 UseCase. (UseCase당 메서드 1개) */
public interface MeasureFrequencyManagementQueryUseCase {

    Page<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable);
}
