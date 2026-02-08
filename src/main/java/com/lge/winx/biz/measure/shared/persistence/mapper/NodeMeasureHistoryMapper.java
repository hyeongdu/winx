package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import com.lge.winx.shared.AppClock;
import org.springframework.stereotype.Component;

@Component
public class NodeMeasureHistoryMapper {

    public NodeMeasureHistory toEntity(NodeMeasureHistoryCreateCommand command, String regId) {
        NodeMeasureHistory history = new NodeMeasureHistory();
        history.setNodeMeasureId(command.getNodeMeasureId());
        history.setNodeBusinessId(command.getNodeBusinessId());
        history.setTrackingId(command.getTrackingId());
        history.setDescription(command.getDescription());
        history.setMeasureLevelCode(command.getMeasureLevelCode());
        history.setMeasureTypeCode(command.getMeasureTypeCode());
        history.setMeasureOwnerId(command.getMeasureOwnerId());
        history.setPmoId(command.getPmoId());
        history.setModuleControllerId(command.getModuleControllerId());
        history.setModuleLeaderId(command.getModuleLeaderId());
        history.setBoardCoachId(command.getBoardCoachId());
        history.setMeasureStatusCode(command.getMeasureStatusCode());
        history.setMeasureFrequencyCode(command.getMeasureFrequencyCode());
        history.setMeasureCustomizedCode(command.getMeasureCustomizedCode());
        history.setAssumptionOfMeasure(command.getAssumptionOfMeasure());
        history.setIsActive(command.getIsActive());
        history.setVersion(command.getVersion());
        history.setMeasureChangeTypeCode(command.getMeasureChangeTypeCode());
        history.setRegId(regId);
        history.setRegDtm(AppClock.nowDateTime());
        return history;
    }

    /** 변경 이력 전용: version=null, is_changed_* 매핑 */
    public NodeMeasureHistory toEntityFromChangeCommand(NodeMeasureHistoryChangeCommand command, String regId) {
        NodeMeasureHistory history = new NodeMeasureHistory();
        history.setNodeMeasureId(command.getNodeMeasureId());
        history.setNodeBusinessId(command.getNodeBusinessId());
        history.setTrackingId(command.getTrackingId());
        history.setDescription(command.getDescription());
        history.setMeasureLevelCode(command.getMeasureLevelCode());
        history.setMeasureTypeCode(command.getMeasureTypeCode());
        history.setMeasureOwnerId(command.getMeasureOwnerId());
        history.setPmoId(command.getPmoId());
        history.setModuleControllerId(command.getModuleControllerId());
        history.setModuleLeaderId(command.getModuleLeaderId());
        history.setBoardCoachId(command.getBoardCoachId());
        history.setMeasureStatusCode(command.getMeasureStatusCode());
        history.setMeasureFrequencyCode(command.getMeasureFrequencyCode());
        history.setMeasureCustomizedCode(command.getMeasureCustomizedCode());
        history.setAssumptionOfMeasure(command.getAssumptionOfMeasure());
        history.setIsActive(command.getIsActive());
        history.setVersion(null);
        history.setMeasureChangeTypeCode(command.getMeasureChangeTypeCode());
        history.setIsChangedDescription(command.getIsChangedDescription());
        history.setIsChangedMeasureLevelCode(command.getIsChangedMeasureLevelCode());
        history.setIsChangedMeasureOwnerId(command.getIsChangedMeasureOwnerId());
        history.setIsChangedPmoId(command.getIsChangedPmoId());
        history.setIsChangedModuleControllerId(command.getIsChangedModuleControllerId());
        history.setIsChangedModuleLeaderId(command.getIsChangedModuleLeaderId());
        history.setIsChangedBoardCoachId(command.getIsChangedBoardCoachId());
        history.setIsChangedIsActive(command.getIsChangedIsActive());
        history.setIsChangedMeasureStatusCode(command.getIsChangedMeasureStatusCode());
        history.setIsChangedMeasureTypeCode(command.getIsChangedMeasureTypeCode());
        history.setIsChangedMeasureFrequencyCode(command.getIsChangedMeasureFrequencyCode());
        history.setIsChangedMeasureCustomizedCode(command.getIsChangedMeasureCustomizedCode());
        history.setIsChangedAssumptionOfMeasure(command.getIsChangedAssumptionOfMeasure());
        history.setRegId(regId);
        history.setRegDtm(AppClock.nowDateTime());
        return history;
    }
}
