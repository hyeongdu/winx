package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedCommandPort;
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
        entity.setUpdDtm(AppClock.nowDateTime());
        measureCustomizedCommandPort.save(entity);
        renumberSortOrder();
        return code;
    }

    /** 전체 행을 현재 순서대로 1..n 재부여. */
    private void renumberSortOrder() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        var now = AppClock.nowDateTime();
        List<MeasureCustomized> list = measureCustomizedCommandPort.findAllOrderBySortOrderAsc();
        for (int i = 0; i < list.size(); i++) {
            MeasureCustomized e = list.get(i);
            e.setSortOrder(i + 1);
            e.setUpdId(updId);
            e.setUpdDtm(now);
            measureCustomizedCommandPort.save(e);
        }
    }
}
