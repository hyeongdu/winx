package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyBusinessManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyBusinessManagementQueryPort;
import com.lge.winx.shared.paging.PageSortUtil;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureFrequencyBusinessManagementQueryService implements MeasureFrequencyBusinessManagementQueryUseCase {

    private static final List<String> SORT_ALLOW_LIST = List.of("sortOrder", "isActive");

    private final MeasureFrequencyBusinessManagementQueryPort measureFrequencyBusinessManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable) {
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);
        return measureFrequencyBusinessManagementQueryPort.findMeasureFrequencyForManagementByBusiness(filter, pageable)
                .map(mapper::toMeasureFrequencyResponse);
    }
}
