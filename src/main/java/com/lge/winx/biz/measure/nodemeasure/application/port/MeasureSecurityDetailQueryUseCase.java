package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityDetailResponse;

public interface MeasureSecurityDetailQueryUseCase {

    MeasureSecurityDetailResponse getDetail(Long businessId, Long measureId, String lang);
}
