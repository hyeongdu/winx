package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.mapper.NodeMeasureMapper;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMeasureCommandAdapter implements NodeMeasureCommandPort {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureMapper nodeMeasureMapper;

    @Override
    public Long save(NodeMeasureCreateCommand command, String regId) {
        return nodeMeasureRepository.save(nodeMeasureMapper.toEntity(command, regId)).getId();
    }
}
