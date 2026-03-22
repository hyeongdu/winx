package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mass Upload — Potential 시트 IL2 후반: 비-Plan 월 합을 DB 연도별 {@code total_amount} 에 가산.
 * Plan 금액은 {@link MassUploadPotentialPlanApplyService} 선행 단계에서 반영한다.
 */
@Component
@RequiredArgsConstructor
public class MassUploadPotentialImplementationApplyService {

    private final MassUploadPotentialApplyExecutor massUploadPotentialApplyExecutor;

    public void applyPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                   Map<String, MeasureAccount> accountByNameEn) {
        massUploadPotentialApplyExecutor.applyImplementationPotentialRows(trackingId, measure, dto, accountByNameEn);
    }
}
