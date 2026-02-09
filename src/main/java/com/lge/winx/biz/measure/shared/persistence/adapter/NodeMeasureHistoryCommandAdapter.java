package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.mapper.NodeMeasureHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMeasureHistoryCommandAdapter implements NodeMeasureHistoryCommandPort {

    private final NodeMeasureHistoryRepository nodeMeasureHistoryRepository;
    private final NodeMeasureHistoryMapper nodeMeasureHistoryMapper;

    @Override
    public Long save(NodeMeasureHistoryCreateCommand command, String regId) {
        return nodeMeasureHistoryRepository.save(nodeMeasureHistoryMapper.toEntity(command, regId)).getId();
    }

    @Override
    public Long saveChangeRecord(NodeMeasureHistoryChangeCommand command, String regId) {
        return nodeMeasureHistoryRepository.save(nodeMeasureHistoryMapper.toEntityFromChangeCommand(command, regId)).getId();
    }
}
