package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyManagementQueryPort;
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
public class MeasureFrequencyManagementQueryService implements MeasureFrequencyManagementQueryUseCase {

    private static final List<String> SORT_ALLOW_LIST = List.of("sortOrder", "isActive");

    private final MeasureFrequencyManagementQueryPort measureFrequencyManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable) {
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);
        return measureFrequencyManagementQueryPort.findMeasureFrequencyForManagement(filter, pageable)
                .map(mapper::toMeasureFrequencyResponse);
    }
}
