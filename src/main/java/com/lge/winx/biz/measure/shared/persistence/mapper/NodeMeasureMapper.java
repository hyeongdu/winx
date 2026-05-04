package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.AppClock;
import org.springframework.stereotype.Component;

@Component
public class NodeMeasureMapper {

    public NodeMeasure toEntity(NodeMeasureCreateCommand command, String regId) {
        NodeMeasure nodeMeasure = new NodeMeasure();
        nodeMeasure.setNodeBusinessId(command.getBusinessId());
        nodeMeasure.setTrackingId(command.getTrackingId());
        nodeMeasure.setName(command.getName());
        nodeMeasure.setDescription(command.getDescription());
        nodeMeasure.setMeasureLevelCode(command.getMeasureLevelCode());
        nodeMeasure.setNodeInitiativeId(command.getInitiativeId());
        nodeMeasure.setMeasureOwnerId(command.getOwnerId());
        nodeMeasure.setCurrencyCode(command.getCurrencyCode() != null ? command.getCurrencyCode() : "KRW");
        nodeMeasure.setPmoId(command.getPmoId());
        nodeMeasure.setModuleLeaderId(command.getModuleLeaderId());
        nodeMeasure.setModuleControllerId(command.getModuleControllerId());
        nodeMeasure.setBoardCoachId(command.getBoardCoachId());
        nodeMeasure.setIsAuthInheritanceDetached(Boolean.TRUE.equals(command.getIsAuthInheritanceDetached()));
        nodeMeasure.setIsSecure(Boolean.FALSE);
        nodeMeasure.setDepartmentCode(command.getDepartmentCode());
        nodeMeasure.setMeasureLegalEntityCode(command.getLegalEntityCode());
        nodeMeasure.setMeasureStatusCode(command.getMeasureStatusCode());
        nodeMeasure.setIsActive(Boolean.TRUE);
        nodeMeasure.setRegId(regId);
        nodeMeasure.setRegDtm(AppClock.nowDateTime());
        return nodeMeasure;
    }
}
