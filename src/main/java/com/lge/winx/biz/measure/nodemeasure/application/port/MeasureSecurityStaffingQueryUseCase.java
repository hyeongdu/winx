package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityStaffingResponse;

public interface MeasureSecurityStaffingQueryUseCase {

    MeasureSecurityStaffingResponse getStaffing(Long businessId, Long measureId, String lang);
}
