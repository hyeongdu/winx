package com.lge.winx.biz.measure.nodemeasure.application.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

/**
 * NodeMeasure → NodeMeasureHistoryChangeCommand 변환. 변경 이력 저장 서비스에서 공통 사용.
 */
public final class NodeMeasureHistoryChangeCommandMapper {

    private NodeMeasureHistoryChangeCommandMapper() {
    }

    public static NodeMeasureHistoryChangeCommand from(NodeMeasure m) {
        NodeMeasureHistoryChangeCommand c = new NodeMeasureHistoryChangeCommand();
        c.setNodeMeasureId(m.getId());
        c.setNodeBusinessId(m.getNodeBusinessId());
        c.setTrackingId(m.getTrackingId());
        c.setDescription(m.getDescription());
        c.setMeasureLevelCode(m.getMeasureLevelCode());
        c.setMeasureTypeCode(m.getMeasureTypeCode());
        c.setMeasureOwnerId(m.getMeasureOwnerId());
        c.setPmoId(m.getPmoId());
        c.setModuleControllerId(m.getModuleControllerId());
        c.setModuleLeaderId(m.getModuleLeaderId());
        c.setBoardCoachId(m.getBoardCoachId());
        c.setMeasureStatusCode(m.getMeasureStatusCode());
        c.setMeasureFrequencyCode(m.getMeasureFrequencyCode());
        c.setMeasureCustomizedCode(m.getMeasureCustomizedCode());
        c.setFromNodeModuleId(null);
        c.setToNodeModuleId(null);
        c.setNodeInitiativeId(m.getNodeInitiativeId());
        c.setAssumptionOfMeasure(m.getAssumptionOfMeasure());
        c.setIsActive(m.getIsActive());
        // 변경된 필드만 true로 설정할 것이므로, 나머지는 false로 초기화
        c.setIsChangedDescription(false);
        c.setIsChangedMeasureLevelCode(false);
        c.setIsChangedMeasureOwnerId(false);
        c.setIsChangedPmoId(false);
        c.setIsChangedModuleControllerId(false);
        c.setIsChangedModuleLeaderId(false);
        c.setIsChangedBoardCoachId(false);
        c.setIsChangedIsActive(false);
        c.setIsChangedMeasureStatusCode(false);
        c.setIsChangedMeasureTypeCode(false);
        c.setIsChangedMeasureFrequencyCode(false);
        c.setIsChangedMeasureCustomizedCode(false);
        c.setIsChangedAssumptionOfMeasure(false);
        c.setIsChangedNodeModuleId(false);
        c.setIsChangedNodeInitiativeId(false);
        return c;
    }
}
