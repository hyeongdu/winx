package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NodeMeasureHistoryQueryAdapter implements NodeMeasureHistoryQueryPort {

    private final NodeMeasureHistoryRepository nodeMeasureHistoryRepository;

    @Override
    public Optional<Integer> findMaxVersionByNodeMeasureId(Long nodeMeasureId) {
        return nodeMeasureHistoryRepository.findTopByNodeMeasureIdOrderByVersionDesc(nodeMeasureId)
                .map(NodeMeasureHistory::getVersion);
    }

    @Override
    public List<NodeMeasureHistory> findByIdIn(List<Long> ids) {
        return nodeMeasureHistoryRepository.findAllById(ids);
    }

    @Override
    public boolean existsByNodeMeasureIdAndMeasureLevelCodeAndMeasureChangeTypeCode(
            Long nodeMeasureId, String measureLevelCode, String measureChangeTypeCode) {
        return nodeMeasureHistoryRepository.existsByNodeMeasureIdAndMeasureLevelCodeAndMeasureChangeTypeCode(
                nodeMeasureId, measureLevelCode, measureChangeTypeCode);
    }
}
