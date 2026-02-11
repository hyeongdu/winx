package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedCreateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedCreateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureCustomizedCreateService implements MeasureCustomizedCreateUseCase {

    private final MeasureCustomizedCommandPort measureCustomizedCommandPort;

    @Override
    @Transactional
    public String create(MeasureCustomizedCreateCommand command) {
        if (measureCustomizedCommandPort.existsByNameIgnoreCase(command.getName())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        String code = measureCustomizedCommandPort.generateNextCode();
        measureCustomizedCommandPort.shiftSortOrderFrom(command.getSortOrder());
        String regId = ContextInfoUtil.getContextMemberNoToString();
        MeasureCustomized entity = new MeasureCustomized();
        entity.setCode(code);
        entity.setName(command.getName());
        entity.setSortOrder(command.getSortOrder());
        entity.setIsActive(command.getIsActive() != null ? command.getIsActive() : true);
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        measureCustomizedCommandPort.save(entity);
        return code;
    }
}
