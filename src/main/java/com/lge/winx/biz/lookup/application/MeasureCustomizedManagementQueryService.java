package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedManagementQueryPort;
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
public class MeasureCustomizedManagementQueryService implements MeasureCustomizedManagementQueryUseCase {

    private static final List<String> SORT_ALLOW_LIST = List.of("sortOrder", "isActive");

    private final MeasureCustomizedManagementQueryPort measureCustomizedManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable) {
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);
        return measureCustomizedManagementQueryPort.findMeasureCustomizedForManagement(filter, pageable)
                .map(mapper::toMeasureCustomizedResponse);
    }
}
