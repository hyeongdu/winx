package com.lge.winx.biz.measure.nodemeasure.application.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

/**
 * NodeMeasure → NodeMeasureHistoryChangeCommand 변환. 변경 이력 저장 서비스에서 공통 사용.
 * node_measure_history 테이블(엔티티)에 있는 컬럼만 매핑한다.
 * (initiative context 조회가 필요하면 {@link com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureHistoryChangeCommandFactory} 사용.)
 */
public final class NodeMeasureHistoryChangeCommandMapper {

    private NodeMeasureHistoryChangeCommandMapper() {
    }

    /**
     * NodeMeasure 기준으로 Command 생성. fromNodeModuleId, toNodeModuleId는 null.
     */
    public static NodeMeasureHistoryChangeCommand from(NodeMeasure m) {
        return from(m, null, null);
    }

    /**
     * NodeMeasure 기준으로 Command 생성 후, 외부에서 받은 fromNodeModuleId, toNodeModuleId를 설정.
     * 노드 이동 등 node_module 변경 이력 저장 시 사용.
     */
    public static NodeMeasureHistoryChangeCommand from(NodeMeasure m, Long fromNodeModuleId, Long toNodeModuleId) {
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
        c.setFromNodeModuleId(fromNodeModuleId);
        c.setToNodeModuleId(toNodeModuleId);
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
