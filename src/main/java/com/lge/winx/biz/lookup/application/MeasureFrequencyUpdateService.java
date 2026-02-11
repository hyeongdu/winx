package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureFrequencyUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyCommandPort;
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
public class MeasureFrequencyUpdateService implements MeasureFrequencyUpdateUseCase {

    private final MeasureFrequencyCommandPort measureFrequencyCommandPort;

    @Override
    @Transactional
    public String update(String code, MeasureFrequencyUpdateCommand command) {
        if (measureFrequencyCommandPort.existsByNameIgnoreCaseAndCodeNot(command.getName(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureFrequencyCommandPort.existsByNameEnIgnoreCaseAndCodeNot(command.getNameEn(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        MeasureFrequency entity = measureFrequencyCommandPort.findByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));
        int newSort = command.getSortOrder();
        if (entity.getSortOrder() != null && !entity.getSortOrder().equals(newSort)) {
            measureFrequencyCommandPort.shiftSortOrderFromExcept(newSort, code);
        }
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setSortOrder(newSort);
        entity.setIsActive(command.getIsActive());
        entity.setUpdId(ContextInfoUtil.getContextMemberNoToString());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureFrequencyCommandPort.save(entity);
        renumberSortOrder();
        return code;
    }

    /** 전체 행을 현재 순서대로 1..n 재부여. */
    private void renumberSortOrder() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        var now = AppClock.nowDateTime();
        List<MeasureFrequency> list = measureFrequencyCommandPort.findAllOrderBySortOrderAsc();
        for (int i = 0; i < list.size(); i++) {
            MeasureFrequency e = list.get(i);
            e.setSortOrder(i + 1);
            e.setUpdId(updId);
            e.setUpdDtm(now);
            measureFrequencyCommandPort.save(e);
        }
    }
}
