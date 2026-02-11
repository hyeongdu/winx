package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureTypeUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureTypeUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeCommandPort;
import java.util.List;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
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
        entity.setUpdDtm(AppClock.nowDateTime());
        measureTypeCommandPort.save(entity);
        renumberSortOrder();
        return code;
    }

    /** 전체 행을 현재 순서대로 1..n 재부여. */
    private void renumberSortOrder() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        var now = AppClock.nowDateTime();
        List<MeasureType> list = measureTypeCommandPort.findAllOrderBySortOrderAsc();
        for (int i = 0; i < list.size(); i++) {
            MeasureType e = list.get(i);
            e.setSortOrder(i + 1);
            e.setUpdId(updId);
            e.setUpdDtm(now);
            measureTypeCommandPort.save(e);
        }
    }
}
