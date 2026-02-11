package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountCreateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureAccountCreateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountCommandPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureAccountCreateService implements MeasureAccountCreateUseCase {

    private final MeasureAccountCommandPort measureAccountCommandPort;

    @Override
    @Transactional
    public String create(MeasureAccountCreateCommand command) {
        if (measureAccountCommandPort.existsByNameIgnoreCase(command.getName())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureAccountCommandPort.existsByNameEnIgnoreCase(command.getNameEn())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        int sortOrder = ensureSortBeforeOtherKpi(command.getSortOrder());
        if (command.getLevel() != null && command.getLevel() == 2 && (command.getParentCode() == null || command.getParentCode().isBlank())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_ACCOUNT_PARENT_REQUIRED);
        }
        String code = measureAccountCommandPort.generateNextCode();
        measureAccountCommandPort.shiftSortOrderFrom(sortOrder);
        String regId = ContextInfoUtil.getContextMemberNoToString();
        MeasureAccount entity = new MeasureAccount();
        entity.setCode(code);
        entity.setLevel(command.getLevel() != null ? command.getLevel() : 1);
        entity.setParentCode(command.getParentCode());
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setSortOrder(sortOrder);
        entity.setIsTotal(command.getIsTotal() != null ? command.getIsTotal() : false);
        entity.setIsDisplay(command.getIsDisplay() != null ? command.getIsDisplay() : true);
        entity.setIsActive(command.getIsActive() != null ? command.getIsActive() : true);
        entity.setRegId(regId);
        measureAccountCommandPort.save(entity);
        return code;
    }

    private int ensureSortBeforeOtherKpi(int requestedSort) {
        return measureAccountCommandPort.getOtherKpiSortOrder()
                .map(otherSort -> requestedSort >= otherSort ? otherSort - 1 : requestedSort)
                .orElse(requestedSort);
    }
}
