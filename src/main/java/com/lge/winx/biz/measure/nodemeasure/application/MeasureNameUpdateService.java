package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureNameUpdateUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MeasureNameUpdateService implements MeasureNameUpdateUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;

    @Override
    public void updateName(Long businessId, Long measureId, String name) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "measureId: " + measureId));

        if (businessId == null || !businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId mismatch");
        }

        if (name == null || name.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "measure name is required");
        }

        String trimmedName = name.trim();

        if (nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(measure.getNodeInitiativeId(), trimmedName)) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }

        nodeMeasureCommandPort.updateName(measureId, trimmedName, ContextInfoUtil.getContextMemberNoToString());
    }
}
