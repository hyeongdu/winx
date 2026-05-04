package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReadersResponse;

public interface MeasureSecurityReadersQueryUseCase {

    MeasureSecurityReadersResponse getReaders(Long businessId, Long measureId, String lang);
}
