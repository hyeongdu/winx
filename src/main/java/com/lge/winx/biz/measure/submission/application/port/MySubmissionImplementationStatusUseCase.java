package com.lge.winx.biz.measure.submission.application.port;

import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;

public interface MySubmissionImplementationStatusUseCase {
    ImplementationStatusResponse getImplementationStatus(Long measureId);
}
