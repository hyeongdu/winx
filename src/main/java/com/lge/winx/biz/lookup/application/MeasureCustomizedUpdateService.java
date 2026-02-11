package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedCommandPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeasureCustomizedUpdateService implements MeasureCustomizedUpdateUseCase {

    private final MeasureCustomizedCommandPort measureCustomizedCommandPort;

    @Override
    @Transactional
    public String update(String code, MeasureCustomizedUpdateCommand command) {
        if (measureCustomizedCommandPort.existsByNameIgnoreCaseAndCodeNot(command.getName(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        MeasureCustomized entity = measureCustomizedCommandPort.findByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));
        int newSort = command.getSortOrder();
        if (entity.getSortOrder() != null && !entity.getSortOrder().equals(newSort)) {
            measureCustomizedCommandPort.shiftSortOrderFromExcept(newSort, code);
        }
        entity.setName(command.getName());
        entity.setSortOrder(newSort);
        entity.setIsActive(command.getIsActive());
        entity.setUpdId(ContextInfoUtil.getContextMemberNoToString());
        entity.setUpdDtm(LocalDateTime.now());
        measureCustomizedCommandPort.save(entity);
        return code;
    }
}
