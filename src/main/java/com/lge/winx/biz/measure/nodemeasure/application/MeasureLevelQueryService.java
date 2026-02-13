package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureLevelItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevel;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureLevelQueryService implements MeasureLevelQueryUseCase {

    private final MeasureLevelJpaRepository measureLevelJpaRepository;

    @Override
    public List<MeasureLevelItemResponse> getMeasureLevelList() {
        return measureLevelJpaRepository.findByIsActiveTrueOrderByCodeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    private MeasureLevelItemResponse toResponse(MeasureLevel entity) {
        return MeasureLevelItemResponse.builder()
                .code(entity.getCode())
                .levelupActionName(entity.getLevelupActionName())
                .gateLevelName(entity.getGateLevelName())
                .build();
    }
}
