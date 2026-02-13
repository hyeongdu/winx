package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureVersionZeroSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * node_measure → node_measure_history version 0 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureVersionZeroSaveService implements NodeMeasureVersionZeroSaveUseCase {

    private static final int VERSION_ZERO = 0;

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;

    @Override
    public void saveVersionZero(Long nodeMeasureId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        NodeMeasureHistoryCreateCommand command = toCommand(measure);
        command.setVersion(VERSION_ZERO);
        String regId = ContextInfoUtil.getContextUser().id();
        nodeMeasureHistoryCommandPort.save(command, regId);
    }

    private static NodeMeasureHistoryCreateCommand toCommand(NodeMeasure m) {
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
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CREATE_PLAN.getCode());
        return c;
    }
}
