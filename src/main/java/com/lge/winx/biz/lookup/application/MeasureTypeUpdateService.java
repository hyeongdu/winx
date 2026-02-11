package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureTypeUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureTypeUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeCommandPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureTypeUpdateService implements MeasureTypeUpdateUseCase {

    private final MeasureTypeCommandPort measureTypeCommandPort;

    @Override
    @Transactional
    public String update(String code, MeasureTypeUpdateCommand command) {
        if (measureTypeCommandPort.existsByNameIgnoreCaseAndCodeNot(command.getName(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureTypeCommandPort.existsByNameEnIgnoreCaseAndCodeNot(command.getNameEn(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        MeasureType entity = measureTypeCommandPort.findByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));
        int newSort = command.getSortOrder();
        if (entity.getSortOrder() != null && !entity.getSortOrder().equals(newSort)) {
            measureTypeCommandPort.shiftSortOrderFromExcept(newSort, code);
        }
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setSortOrder(newSort);
        entity.setIsActive(command.getIsActive());
        entity.setUpdId(ContextInfoUtil.getContextMemberNoToString());
        entity.setUpdDtm(LocalDateTime.now());
        measureTypeCommandPort.save(entity);
        return code;
    }
}
