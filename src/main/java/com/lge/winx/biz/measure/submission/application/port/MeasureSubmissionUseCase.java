package com.lge.winx.biz.measure.submission.application.port;

import com.lge.winx.biz.measure.submission.api.dto.request.SubmitMeasureRequest;

public interface MeasureSubmissionUseCase {
    void submit(Long measureId, SubmitMeasureRequest request);
}
