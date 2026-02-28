package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLogJpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureLogQueryAdapter implements MeasureLogQueryPort {

    private final MeasureLogJpaRepository measureLogJpaRepository;

    @Override
    public boolean existsByNodeMeasureIdAndTargetCodesAndRegDtmAfter(
            Long nodeMeasureId, List<String> targetCodes, LocalDateTime after) {
        return measureLogJpaRepository
                .existsByNodeMeasureIdAndMeasureLogTargetCodeInAndRegDtmAfter(
                        nodeMeasureId, targetCodes, after);
    }
}
