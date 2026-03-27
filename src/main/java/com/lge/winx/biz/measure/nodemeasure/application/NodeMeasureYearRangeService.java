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

import java.time.LocalDate;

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

        int currentYear = LocalDate.now().getYear();

        NodeMeasureYearRangeResponse response = new NodeMeasureYearRangeResponse();
        nodeMeasureQueryPort.findYearRangeByBusinessId(businessId).ifPresentOrElse(
                range -> {
                    response.setMinYear(range.getStartYear());
                    response.setMaxYear(range.getEndYear());
                },
                () -> {
                    response.setMinYear(currentYear);
                    response.setMaxYear(currentYear);
                }
        );
        return response;
    }
}
