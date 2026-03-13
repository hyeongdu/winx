package com.lge.winx.biz.measure.submission.application.port;

import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import java.util.List;

public interface MySubmissionMeasureListUseCase {

    /**
     * 현재 로그인한 사용자의 Measure 제출 현황 목록 조회
     */
    List<MySubmissionMeasureItemResponse> getMySubmissionMeasures(Long businessId, String search);
}
