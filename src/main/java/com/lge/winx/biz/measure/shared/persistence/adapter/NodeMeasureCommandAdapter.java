package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.mapper.NodeMeasureMapper;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.shared.AppClock;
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

    @Override
    public void updateTemporary(Long measureId, NodeMeasureTemporarySaveCommand command, String updId) {
        nodeMeasureRepository.updateTemporary(
                measureId,
                command.getInitiativeId(),
                command.getName(),
                command.getLegalEntityCode(),
                command.getCostCenterCode(),
                command.getMeasureOwnerId(),
                command.getStartYear(),
                command.getEndYear(),
                command.getMeasureTypeCode(),
                updId,
                AppClock.nowDateTime()
        );
    }

    @Override
    public void updateName(Long measureId, String name, String updId) {
        nodeMeasureRepository.updateName(measureId, name, updId, AppClock.nowDateTime());
    }

    @Override
    public void updateStaffing(Long measureId,
                               Long pmoId,
                               Long moduleLeaderId,
                               Long moduleControllerId,
                               Long boardCoachId,
                               Long measureOwnerId,
                               String updId) {
        nodeMeasureRepository.updateStaffing(
                measureId,
                pmoId,
                moduleLeaderId,
                moduleControllerId,
                boardCoachId,
                measureOwnerId,
                updId,
                AppClock.nowDateTime()
        );
    }
}
