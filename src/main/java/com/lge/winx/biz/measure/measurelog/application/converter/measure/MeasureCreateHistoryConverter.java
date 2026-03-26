package com.lge.winx.biz.measure.measurelog.application.converter.measure;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import org.springframework.stereotype.Component;

@Component
public class MeasureCreateHistoryConverter {

    public NodeMeasureHistoryCreateCommand convert(NodeMeasure m, Long moduleId) {
        NodeMeasureHistoryCreateCommand c = new NodeMeasureHistoryCreateCommand();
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
        c.setNodeInitiativeId(m.getNodeInitiativeId());
        c.setAssumptionOfMeasure(m.getAssumptionOfMeasure());
        c.setIsActive(m.getIsActive());
        // 최초 생성(01)은 version 관리 비대상이라 null로 저장.
        c.setVersion(null);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CREATE.getCode());
        c.setFromNodeModuleId(moduleId);
        c.setToNodeModuleId(moduleId);
        return c;
    }
}
