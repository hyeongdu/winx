package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureYearRangeResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureYearRangeUseCase;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureYearRangeService implements NodeMeasureYearRangeUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    @Override
    public NodeMeasureYearRangeResponse getYearRange(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        NodeMeasureYearRangeDto range = nodeMeasureQueryPort.findYearRangeByBusinessId(businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "businessId: " + businessId));

        NodeMeasureYearRangeResponse response = new NodeMeasureYearRangeResponse();
        response.setMinYear(range.getStartYear());
        response.setMaxYear(range.getEndYear());
        return response;
    }
}
