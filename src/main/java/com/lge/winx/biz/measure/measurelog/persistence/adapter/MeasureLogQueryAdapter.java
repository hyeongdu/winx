package com.lge.winx.biz.measure.measurelog.persistence.adapter;

import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.measurelog.persistence.repository.MeasureLogQueryRepository;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLogJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MeasureLogQueryAdapter implements MeasureLogQueryPort {

    private final MeasureLogQueryRepository measureLogQueryRepository;

    private final MeasureLogJpaRepository measureLogJpaRepository;

    @Override
    public Page<MeasureLog> searchMeasureLogs(Long nodeMeasureId, MeasureHistorySearchRequest request,
            Pageable pageable) {
        return measureLogQueryRepository.searchMeasureLogs(nodeMeasureId, request, pageable);
    }

    @Override
    public boolean existsByNodeMeasureIdAndTargetCodesAndRegDtmAfter(
            Long nodeMeasureId, List<String> targetCodes, LocalDateTime after) {
        return measureLogJpaRepository
                .existsByNodeMeasureIdAndMeasureLogTargetCodeInAndRegDtmAfter(
                        nodeMeasureId, targetCodes, after);
    }
}
