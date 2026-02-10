package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureSpecificationHistoryUseCase {
    Page<SpecificationHistoryItemResponse> getHistory(Long id, String lang, Pageable pageable);
}