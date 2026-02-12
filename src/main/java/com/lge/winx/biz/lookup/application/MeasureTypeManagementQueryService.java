package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureTypeManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeManagementQueryPort;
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
public class MeasureTypeManagementQueryService implements MeasureTypeManagementQueryUseCase {

    private static final List<String> SORT_ALLOW_LIST = List.of("sortOrder", "isActive");

    private final MeasureTypeManagementQueryPort measureTypeManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureTypeManagementResponse> getMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable) {
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);
        return measureTypeManagementQueryPort.findMeasureTypeForManagement(filter, pageable)
                .map(mapper::toMeasureTypeResponse);
    }
}
