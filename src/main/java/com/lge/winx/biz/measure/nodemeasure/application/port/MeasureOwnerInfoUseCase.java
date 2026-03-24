package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureOwnerInfoResponse;

public interface MeasureOwnerInfoUseCase {
    MeasureOwnerInfoResponse getOwnerInfo(Long measureOwnerId);
}
