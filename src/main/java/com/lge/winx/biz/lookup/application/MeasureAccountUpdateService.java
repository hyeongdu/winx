package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.LookupConstants;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureAccountUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountCommandPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureAccountUpdateService implements MeasureAccountUpdateUseCase {

    private final MeasureAccountCommandPort measureAccountCommandPort;

    @Override
    @Transactional
    public String update(String code, MeasureAccountUpdateCommand command) {
        if (measureAccountCommandPort.existsByNameIgnoreCaseAndCodeNot(command.getName(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureAccountCommandPort.existsByNameEnIgnoreCaseAndCodeNot(command.getNameEn(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        MeasureAccount entity = measureAccountCommandPort.findByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));
        boolean isOtherKpi = LookupConstants.MEASURE_ACCOUNT_OTHER_KPI_CODE.equals(code);
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setIsActive(command.getIsActive());
        if (!isOtherKpi) {
            int newSort = ensureSortBeforeOtherKpi(command.getSortOrder());
            if (entity.getSortOrder() != null && !entity.getSortOrder().equals(newSort)) {
                measureAccountCommandPort.shiftSortOrderFromExcept(newSort, code);
            }
            entity.setSortOrder(newSort);
        }
        entity.setUpdId(ContextInfoUtil.getContextMemberNoToString());
        entity.setUpdDtm(LocalDateTime.now());
        measureAccountCommandPort.save(entity);
        return code;
    }

    private int ensureSortBeforeOtherKpi(int requestedSort) {
        return measureAccountCommandPort.getOtherKpiSortOrder()
                .map(otherSort -> requestedSort >= otherSort ? otherSort - 1 : requestedSort)
                .orElse(requestedSort);
    }
}
