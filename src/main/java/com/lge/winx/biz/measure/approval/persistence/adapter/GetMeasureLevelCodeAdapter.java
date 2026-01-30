package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.GetMeasureLevelCodePort;
import com.lge.winx.biz.measure.approval.persistence.repository.NodeMeasureJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class GetMeasureLevelCodeAdapter implements GetMeasureLevelCodePort {

    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Override
    public Optional<String> getMeasureLevelCodeByNodeMeasureId(Long nodeMeasureId) {
        return nodeMeasureJpaRepository.findById(nodeMeasureId)
                .map(measure -> measure.getMeasureLevelCode());
    }
}
