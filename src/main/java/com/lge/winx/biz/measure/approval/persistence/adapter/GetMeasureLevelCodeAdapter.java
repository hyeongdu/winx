package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.GetMeasureLevelCodePort;
import com.lge.winx.biz.measure.approval.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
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

    @Override
    public Optional<Long> getNodeMeasureIdByInitiativeId(Long initiativeId) {
        return nodeMeasureJpaRepository.findFirstByNodeInitiativeIdOrderByIdAsc(initiativeId)
                .map(NodeMeasure::getId);
    }
}
