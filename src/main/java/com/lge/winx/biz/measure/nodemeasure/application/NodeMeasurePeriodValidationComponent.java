package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Measure 기간(startYear/endYear) 검증 공통 컴포넌트.
 */
@Slf4j
@Component
public class NodeMeasurePeriodValidationComponent {

    /**
     * IL0 제외 레벨에서 startYear 수정 금지.
     */
    public void validateStartYearNotChangedForNonIL0(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        Integer requestStartYear = request.getStartYear();
        Integer measureStartYear = measure.getStartYear();
        if (requestStartYear != null && measureStartYear != null && !requestStartYear.equals(measureStartYear)) {
            log.warn(
                    "measure period validation failed: startYear change not allowed. measureId={}, requestStartYear={}, measureStartYear={}",
                    measure.getId(),
                    requestStartYear,
                    measureStartYear);
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    BaseErrorCode.INVALID_REQUEST.getValue() + " [startYear: IL0 제외 레벨에서는 변경 불가]");
        }
    }

    /**
     * IL2 이상에서 endYear 축소 금지.
     */
    public void validateEndYearNotReducedForIL2OrAbove(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        Integer requestEndYear = request.getEndYear();
        Integer measureEndYear = measure.getEndYear();
        if (requestEndYear != null && measureEndYear != null && requestEndYear < measureEndYear) {
            log.warn(
                    "measure period validation failed: endYear reduction not allowed. measureId={}, requestEndYear={}, measureEndYear={}",
                    measure.getId(),
                    requestEndYear,
                    measureEndYear);
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    BaseErrorCode.INVALID_REQUEST.getValue() + " [endYear: IL2 이상에서는 축소 불가]");
        }
    }
}
