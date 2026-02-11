package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureAccountManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountManagementQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureAccountManagementQueryService implements MeasureAccountManagementQueryUseCase {

    private final MeasureAccountManagementQueryPort measureAccountManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureAccountManagementResponse> getMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable) {
        return measureAccountManagementQueryPort.findMeasureAccountForManagement(filter, pageable)
                .map(mapper::toMeasureAccountResponse);
    }
}
