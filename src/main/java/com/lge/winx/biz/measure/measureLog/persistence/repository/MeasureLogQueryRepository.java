package com.lge.winx.biz.measure.measureLog.persistence.repository;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeasureLogQueryRepository {
    Page<MeasureLog> searchMeasureLogs(Long nodeMeasureId, MeasureHistorySearchRequest request, Pageable pageable);
}
