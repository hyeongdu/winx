package com.lge.winx.biz.measure.measureLog.persistence.adapter;

import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.repository.MeasureLogQueryRepository;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureLogQueryAdapter implements MeasureLogQueryPort {

    private final MeasureLogQueryRepository measureLogQueryRepository;

    @Override
    public Page<MeasureLog> searchMeasureLogs(Long nodeMeasureId, MeasureHistorySearchRequest request,
            Pageable pageable) {
        return measureLogQueryRepository.searchMeasureLogs(nodeMeasureId, request, pageable);
    }
}
