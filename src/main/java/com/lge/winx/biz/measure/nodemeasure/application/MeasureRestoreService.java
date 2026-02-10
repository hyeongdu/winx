package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureRestoreUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MeasureRestoreService implements MeasureRestoreUseCase {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    @Override
    public void restore(Long businessId, Long measureId) {
        String creatorId = ContextInfoUtil.getContextMemberNoToString();
        if (businessId == null || measureId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
        if (Boolean.TRUE.equals(measure.getIsActive())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        nodeMeasureCommandPort.updateIsActive(businessId, measureId, true, creatorId);
    }
}
