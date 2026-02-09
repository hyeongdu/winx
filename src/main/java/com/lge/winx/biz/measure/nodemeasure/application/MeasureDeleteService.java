package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureDeleteUseCase;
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
public class MeasureDeleteService implements MeasureDeleteUseCase {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    @Override
    public void delete(Long businessId, Long measureId) {
        String creatorId = ContextInfoUtil.getContextMemberNoToString();
        if (businessId == null || measureId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
        if (Boolean.FALSE.equals(measure.getIsActive())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        nodeMeasureCommandPort.updateIsActive(businessId, measureId, false, creatorId);
    }
}
