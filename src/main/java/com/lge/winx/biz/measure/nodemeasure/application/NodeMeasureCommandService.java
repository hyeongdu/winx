package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.TrackingIdGenerator;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureCommandService implements NodeMeasureCommandUseCase {

    private static final MeasureLevelCode INIT_MEASURE_LEVEL_CODE = MeasureLevelCode.IDENTIFICATION;
    private static final ComMeasureStatusCode INIT_MEASURE_STATUS_CODE = ComMeasureStatusCode.START;
    private static final ComMeasureChangeTypeCode INIT_MEASURE_CHANGE_TYPE_CODE = ComMeasureChangeTypeCode.CREATE;
    private static final ComMeasureLogTargetCode INIT_MEASURE_LOG_TARGET_CODE = ComMeasureLogTargetCode.MEASURE;
    private static final ComMeasureLogTypeCode INIT_MEASURE_LOG_TYPE_CODE = ComMeasureLogTypeCode.MEASURE_CREATE;

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final MeasureLogCommandPort measureLogCommandPort;
    private final TrackingIdGenerator trackingIdGenerator;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @Override
    public Long create(CreateNodeMeasureRequest request) {
        String creatorId = ContextInfoUtil.getContextMemberNoToString();

        Long businessId = request.getBusinessId();
        if (nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(businessId, request.getName())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }

        if (request.getInitiativeId() == null) {
            prepareContextWhenInitiativeNull(request);
        } else {
            // validateContextWhenInitiativePresent(request);
        }

        String trackingId = trackingIdGenerator.generate();

        NodeMeasureCreateCommand command = new NodeMeasureCreateCommand();
        command.setTrackingId(trackingId);
        command.setBusinessId(businessId);
        command.setMeasureLevelCode(INIT_MEASURE_LEVEL_CODE.getCode());
        command.setMeasureStatusCode(INIT_MEASURE_STATUS_CODE.getCode());
        command.setName(request.getName());
        command.setDescription(request.getDescription());
        command.setInitiativeId(request.getInitiativeId());
        command.setOwnerId(request.getMeasureOwnerId());
        command.setPmoId(request.getPmoId());
        command.setModuleLeaderId(request.getModuleLeaderId());
        command.setModuleControllerId(request.getModuleControllerId());
        command.setBoardCoachId(request.getBoardCoachId());

        Long nodeMeasureId = nodeMeasureCommandPort.save(command, creatorId);

        NodeMeasureHistoryCreateCommand historyCommand = new NodeMeasureHistoryCreateCommand();
        historyCommand.setNodeMeasureId(nodeMeasureId);
        historyCommand.setNodeBusinessId(request.getBusinessId());
        historyCommand.setTrackingId(trackingId);
        historyCommand.setMeasureLevelCode(INIT_MEASURE_LEVEL_CODE.getCode());
        historyCommand.setMeasureOwnerId(request.getMeasureOwnerId());
        historyCommand.setPmoId(request.getPmoId());
        historyCommand.setModuleControllerId(request.getModuleControllerId());
        historyCommand.setModuleLeaderId(request.getModuleLeaderId());
        historyCommand.setBoardCoachId(request.getBoardCoachId());
        historyCommand.setMeasureStatusCode(INIT_MEASURE_STATUS_CODE.getCode());
        historyCommand.setMeasureChangeTypeCode(INIT_MEASURE_CHANGE_TYPE_CODE.getCode());

        Long historyId = nodeMeasureHistoryCommandPort.save(historyCommand, creatorId);

        measureLogCommandPort.save(nodeMeasureId,
                INIT_MEASURE_LEVEL_CODE.getCode(),
                INIT_MEASURE_LOG_TARGET_CODE.getCode(),
                INIT_MEASURE_LOG_TYPE_CODE.getCode(),
                historyId);

        return nodeMeasureId;
    }

    private void prepareContextWhenInitiativeNull(CreateNodeMeasureRequest request) {
        InitiativeContextDto tempContext = tempInitiativeContextQueryUseCase.getTempContext(request.getBusinessId());

        request.setModuleId(tempContext.getModuleId());
        request.setWorkstreamId(tempContext.getWorkstreamId());
        request.setProjectId(tempContext.getProjectId());
        request.setInitiativeId(tempContext.getInitiativeId());

    }

    private void validateContextWhenInitiativePresent(CreateNodeMeasureRequest request) {
        Optional<InitiativeContextDto> optionalInitiativeContextDto = initiativeContextQueryPort
                .findContextByInitiativeId(request.getInitiativeId());

        InitiativeContextDto context = optionalInitiativeContextDto
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));

        validateSame(context.getBusinessId(), request.getBusinessId());
        validateSame(context.getModuleId(), request.getModuleId());
        validateSame(context.getWorkstreamId(), request.getWorkstreamId());
        validateSame(context.getProjectId(), request.getProjectId());
        validateSame(context.getInitiativeId(), request.getInitiativeId());
    }

    private void validateSame(Long expected, Long actual) {
        if (!Objects.equals(expected, actual)) {
            log.info("Validation failed: expected={}, actual={}", expected, actual);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }
}
