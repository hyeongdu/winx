package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import com.lge.winx.shared.AppClock;
import org.springframework.stereotype.Component;

/**
 * node_measure_history 매핑: 당시 데이터 전부를 history 에 옮기고, is_changed_* 로 변경 여부만 구분. 당시 없던 값만 null.
 */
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
        history.setFromNodeModuleId(command.getFromNodeModuleId());
        history.setToNodeModuleId(command.getToNodeModuleId());
        history.setNodeInitiativeId(command.getNodeInitiativeId());
        history.setAssumptionOfMeasure(command.getAssumptionOfMeasure());
        history.setIsActive(command.getIsActive());
        history.setVersion(command.getVersion());
        history.setMeasureChangeTypeCode(command.getMeasureChangeTypeCode());
        history.setIsChangedDescription(defaultFalse(command.getIsChangedDescription()));
        history.setIsChangedMeasureLevelCode(defaultFalse(command.getIsChangedMeasureLevelCode()));
        history.setIsChangedMeasureOwnerId(defaultFalse(command.getIsChangedMeasureOwnerId()));
        history.setIsChangedPmoId(defaultFalse(command.getIsChangedPmoId()));
        history.setIsChangedModuleControllerId(defaultFalse(command.getIsChangedModuleControllerId()));
        history.setIsChangedModuleLeaderId(defaultFalse(command.getIsChangedModuleLeaderId()));
        history.setIsChangedBoardCoachId(defaultFalse(command.getIsChangedBoardCoachId()));
        history.setIsChangedIsActive(defaultFalse(command.getIsChangedIsActive()));
        history.setIsChangedMeasureStatusCode(defaultFalse(command.getIsChangedMeasureStatusCode()));
        history.setIsChangedMeasureTypeCode(defaultFalse(command.getIsChangedMeasureTypeCode()));
        history.setIsChangedMeasureFrequencyCode(defaultFalse(command.getIsChangedMeasureFrequencyCode()));
        history.setIsChangedMeasureCustomizedCode(defaultFalse(command.getIsChangedMeasureCustomizedCode()));
        history.setIsChangedAssumptionOfMeasure(defaultFalse(command.getIsChangedAssumptionOfMeasure()));
        history.setIsChangedNodeModuleId(defaultFalse(command.getIsChangedNodeModuleId()));
        history.setIsChangedNodeInitiativeId(defaultFalse(command.getIsChangedNodeInitiativeId()));
        history.setRegId(regId);
        history.setRegDtm(AppClock.nowDateTime());
        return history;
    }

    private static Boolean defaultFalse(Boolean value) {
        return value != null ? value : Boolean.FALSE;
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
        history.setFromNodeModuleId(command.getFromNodeModuleId());
        history.setToNodeModuleId(command.getToNodeModuleId());
        history.setNodeInitiativeId(command.getNodeInitiativeId());
        history.setAssumptionOfMeasure(command.getAssumptionOfMeasure());
        history.setIsActive(command.getIsActive());
        history.setVersion(command.getVersion());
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
        history.setIsChangedNodeModuleId(command.getIsChangedNodeModuleId());
        history.setIsChangedNodeInitiativeId(command.getIsChangedNodeInitiativeId());
        history.setCurrencyCode(command.getCurrencyCode());
        history.setIsChangedCurrencyCode(command.getIsChangedCurrencyCode());
        history.setRegId(regId);
        history.setRegDtm(AppClock.nowDateTime());
        return history;
    }
}
