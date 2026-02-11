package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureFrequencyCreateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyCreateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureFrequencyCreateService implements MeasureFrequencyCreateUseCase {

    private final MeasureFrequencyCommandPort measureFrequencyCommandPort;

    @Override
    @Transactional
    public String create(MeasureFrequencyCreateCommand command) {
        if (measureFrequencyCommandPort.existsByNameIgnoreCase(command.getName())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureFrequencyCommandPort.existsByNameEnIgnoreCase(command.getNameEn())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        String code = measureFrequencyCommandPort.generateNextCode();
        measureFrequencyCommandPort.shiftSortOrderFrom(command.getSortOrder());
        String regId = ContextInfoUtil.getContextMemberNoToString();
        MeasureFrequency entity = new MeasureFrequency();
        entity.setCode(code);
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setSortOrder(command.getSortOrder());
        entity.setIsActive(command.getIsActive() != null ? command.getIsActive() : true);
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        measureFrequencyCommandPort.save(entity);
        return code;
    }
}
