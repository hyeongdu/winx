package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureTypeBusinessManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeBusinessManagementQueryPort;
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
public class MeasureTypeBusinessManagementQueryService implements MeasureTypeBusinessManagementQueryUseCase {

    private static final List<String> SORT_ALLOW_LIST = List.of("sortOrder", "isActive");

    private final MeasureTypeBusinessManagementQueryPort measureTypeBusinessManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureTypeManagementResponse> getMeasureTypeForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable) {
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);
        return measureTypeBusinessManagementQueryPort.findMeasureTypeForManagementByBusiness(filter, pageable)
                .map(mapper::toMeasureTypeResponse);
    }
}
