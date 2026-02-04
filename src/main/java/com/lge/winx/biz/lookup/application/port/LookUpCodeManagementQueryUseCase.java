package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasurePeriodManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Lookup 테이블 관리 페이지용 조회 UseCase.
 * 페이지네이션 필수. 검색 조건(키워드, 활성여부) 옵션, 조건 없으면 전체 조회, 조건 조합 가능.
 */
public interface LookUpCodeManagementQueryUseCase {

    Page<MeasureTypeManagementResponse> getMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable);

    List<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagement();

    List<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagement();

    List<MeasureAccountManagementResponse> getMeasureAccountForManagement();

    List<MeasurePeriodManagementResponse> getMeasurePeriodForManagement();

    Page<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable);

    Page<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable);

    Page<MeasureAccountManagementResponse> getMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable);

    Page<MeasurePeriodManagementResponse> getMeasurePeriodForManagement(ManagementListFilter filter, Pageable pageable);
}
