package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.application.mapper.LookUpManagementResponseMapper;
import com.lge.winx.biz.lookup.application.port.MeasureAccountManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountManagementQueryPort;
import com.lge.winx.shared.paging.PageSortUtil;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureAccountManagementQueryService implements MeasureAccountManagementQueryUseCase {

    private static final List<String> SORT_ALLOW_LIST = List.of("sortOrder", "isActive", "sortOrderParentChild");

    private final MeasureAccountManagementQueryPort measureAccountManagementQueryPort;
    private final LookUpManagementResponseMapper mapper;

    @Override
    public Page<MeasureAccountManagementResponse> getMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable) {
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);
        Page<MeasureAccount> page = measureAccountManagementQueryPort.findMeasureAccountForManagement(filter, pageable);
        List<MeasureAccount> content = page.getContent();
        Set<String> parentCodes = content.stream()
                .filter(e -> e.getLevel() != null && e.getLevel() == 2 && e.getParentCode() != null)
                .map(MeasureAccount::getParentCode)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> parentByCode = measureAccountManagementQueryPort.findMeasureAccountsByCodeIn(parentCodes).stream()
                .collect(Collectors.toMap(MeasureAccount::getCode, p -> p));
        return page.map(e -> mapper.toMeasureAccountResponse(e, parentByCode.get(e.getParentCode())));
    }

    @Override
    public List<MeasureAccountManagementResponse> getMeasureAccountForManagementAll(MeasureAccountListFilter filter) {
        List<MeasureAccount> content = measureAccountManagementQueryPort.findMeasureAccountForManagementAll(filter);
        Set<String> parentCodes = content.stream()
                .filter(e -> e.getLevel() != null && e.getLevel() == 2 && e.getParentCode() != null)
                .map(MeasureAccount::getParentCode)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> parentByCode = measureAccountManagementQueryPort.findMeasureAccountsByCodeIn(parentCodes).stream()
                .collect(Collectors.toMap(MeasureAccount::getCode, p -> p));
        return content.stream()
                .map(e -> mapper.toMeasureAccountResponse(e, parentByCode.get(e.getParentCode())))
                .toList();
    }
}
