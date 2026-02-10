package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureSpecificationHistoryQueryRepository {

    Page<SpecificationHistoryItemResponse> findSpecificationHistory(Long nodeMeasureId, Pageable pageable);
}
