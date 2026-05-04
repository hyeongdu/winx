package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class MeasureSecurityContentAccessEnsureService implements MeasureSecurityContentAccessEnsureUseCase {

    private final MeasureSecurityAccessEvaluator measureSecurityAccessEvaluator;

    @Override
    public void ensureCurrentUserMayViewMeasureData(Long businessId, Long measureId) {
        MeasureSecurityAccessSnapshot snap = measureSecurityAccessEvaluator.evaluate(
                businessId, measureId, ContextInfoUtil.getContextMemberNoToLong());
        if (snap.secure() && !snap.viewerHasReadPermission()) {
            log.warn(
                    "Measure content access denied | measureId={} businessId={} viewerUserId={}",
                    measureId,
                    businessId,
                    ContextInfoUtil.getContextMemberNoToLong());
            throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
        }
    }
}
