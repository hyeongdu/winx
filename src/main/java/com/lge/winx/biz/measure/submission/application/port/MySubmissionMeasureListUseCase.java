package com.lge.winx.biz.measure.submission.application.port;

import com.lge.winx.biz.measure.submission.api.dto.request.MySubmissionMeasureListRequest;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import org.springframework.data.domain.Page;

public interface MySubmissionMeasureListUseCase {

    Page<MySubmissionMeasureItemResponse> getMySubmissionMeasures(MySubmissionMeasureListRequest request);
}
