package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;

@Repository
@RequiredArgsConstructor
public class NodeMeasureHistoryQueryAdapter implements NodeMeasureHistoryQueryPort {

    private final NodeMeasureHistoryRepository nodeMeasureHistoryRepository;

    @Override
    public int getNextVersion(Long nodeMeasureId) {
        return nodeMeasureHistoryRepository.findTopByNodeMeasureIdOrderByVersionDesc(nodeMeasureId)
                .map(h -> (h.getVersion() == null ? 0 : h.getVersion()) + 1)
                .orElse(0);
    }

    @Override
    public List<NodeMeasureHistory> findByIdIn(List<Long> ids) {
        return nodeMeasureHistoryRepository.findAllById(ids);
    }
}
