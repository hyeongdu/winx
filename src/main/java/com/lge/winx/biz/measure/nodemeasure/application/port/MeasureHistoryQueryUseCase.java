package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureHistoryItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeasureHistoryQueryUseCase {
    Page<MeasureHistoryItemResponse> getMeasureHistory(Long nodeMeasureId, MeasureHistorySearchRequest request, Pageable pageable);
}
