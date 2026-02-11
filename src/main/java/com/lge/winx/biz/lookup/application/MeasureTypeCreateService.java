package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureTypeCreateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureTypeCreateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureTypeCreateService implements MeasureTypeCreateUseCase {

    private final MeasureTypeCommandPort measureTypeCommandPort;

    @Override
    @Transactional
    public String create(MeasureTypeCreateCommand command) {
        if (measureTypeCommandPort.existsByNameIgnoreCase(command.getName())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureTypeCommandPort.existsByNameEnIgnoreCase(command.getNameEn())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        String code = measureTypeCommandPort.generateNextCode();
        measureTypeCommandPort.shiftSortOrderFrom(command.getSortOrder());
        String regId = ContextInfoUtil.getContextMemberNoToString();
        MeasureType entity = new MeasureType();
        entity.setCode(code);
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setSortOrder(command.getSortOrder());
        entity.setIsActive(command.getIsActive() != null ? command.getIsActive() : true);
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        measureTypeCommandPort.save(entity);
        return code;
    }
}
