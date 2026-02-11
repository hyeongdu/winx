package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureTypeManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeManagementQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureTypeManagementQueryService implements MeasureTypeManagementQueryUseCase {

    private final MeasureTypeManagementQueryPort measureTypeManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureTypeManagementResponse> getMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureTypeManagementQueryPort.findMeasureTypeForManagement(filter, pageable)
                .map(mapper::toMeasureTypeResponse);
    }
}
