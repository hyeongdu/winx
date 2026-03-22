package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mass Upload — Potential 시트 적용 (IL1). Plan 금액 컬럼만 합산.
 */
@Component
@RequiredArgsConstructor
public class MassUploadPotentialPlanApplyService {

    private final MassUploadPotentialApplyExecutor massUploadPotentialApplyExecutor;

    public void applyPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                   Map<String, MeasureAccount> accountByNameEn) {
        massUploadPotentialApplyExecutor.applyPlanPotentialRows(trackingId, measure, dto, accountByNameEn);
    }
}
