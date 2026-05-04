package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityAccessResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityAccessQueryUseCase;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureSecurityAccessQueryService implements MeasureSecurityAccessQueryUseCase {

    private final MeasureSecurityAccessEvaluator measureSecurityAccessEvaluator;

    @Override
    public MeasureSecurityAccessResponse getCurrentUserAccess(Long businessId, Long measureId) {
        MeasureSecurityAccessSnapshot snap = measureSecurityAccessEvaluator.evaluate(
                businessId, measureId, ContextInfoUtil.getContextMemberNoToLong());
        return new MeasureSecurityAccessResponse(snap.secure(), snap.viewerHasReadPermission());
    }
}
