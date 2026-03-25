package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.alarm.application.dto.MeasureCreatedStatusChangeAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.MeasureCreatedStatusChangeAlarmNotifyUseCase;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeOwnerContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePathQueryPort;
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

    private static final MeasureLevelCode INIT_MEASURE_LEVEL_CODE = MeasureLevelCode.IL0;
    private static final ComMeasureStatusCode INIT_MEASURE_STATUS_CODE = ComMeasureStatusCode.Ready;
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
    private final InitiativeOwnerContextQueryUseCase initiativeOwnerContextQueryUseCase;
    private final NodePathQueryPort nodePathQueryPort;
    private final MeasureCreatedStatusChangeAlarmNotifyUseCase measureCreatedStatusChangeAlarmNotifyUseCase;

    @Override
    public Long create(CreateNodeMeasureRequest request) {
        String creatorId = ContextInfoUtil.getContextMemberNoToString();

        //필수값 검증
        validateRequiredFields(request);

        // Initiative 하위에서는 Measure Name 중복이 안됨
        validateDuplicateMeasureName(request);

        // 클라이언트가 initiativeId를 보낸 경우(TMP 보정 아님)에만 Initiative staffing을 Measure로 이관
        boolean initiativeIdFromClient = request.getInitiativeId() != null;

        // Initiative ID가 없으면 TMP 이동
        // 있으면 해당  트리 구조 검증
        resolveInitiativeContext(request);

        // 있다면, 권한 상속
        if (initiativeIdFromClient) {
            applyInitiativeStaffingToRequest(request);
        }

        String trackingId = trackingIdGenerator.generate();

        NodeMeasureCreateCommand command = NodeMeasureCreateCommand.of(
                request,
                trackingId,
                INIT_MEASURE_LEVEL_CODE.getCode(),
                INIT_MEASURE_STATUS_CODE.getCode()
        );

        Long nodeMeasureId = nodeMeasureCommandPort.save(command, creatorId);

        NodeMeasureHistoryCreateCommand historyCommand = NodeMeasureHistoryCreateCommand.of(
                request,
                nodeMeasureId,
                trackingId,
                INIT_MEASURE_LEVEL_CODE.getCode(),
                INIT_MEASURE_STATUS_CODE.getCode(),
                INIT_MEASURE_CHANGE_TYPE_CODE.getCode()
        );
        // create 시 initiative 기준 module id로 from/to 동일 설정, nodeInitiativeId는 of()에서 이미 설정됨
        InitiativeContextDto initiativeContext = initiativeContextQueryPort.findContextByInitiativeId(request.getInitiativeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
        Long moduleId = initiativeContext.getModuleId();
        historyCommand.setFromNodeModuleId(moduleId);
        historyCommand.setToNodeModuleId(moduleId);

        Long historyId = nodeMeasureHistoryCommandPort.save(historyCommand, creatorId);

        measureLogCommandPort.save(nodeMeasureId,
                INIT_MEASURE_LEVEL_CODE.getCode(),
                INIT_MEASURE_LOG_TARGET_CODE.getCode(),
                INIT_MEASURE_LOG_TYPE_CODE.getCode(),
                historyId);

        // Measure 생성(IL0/Ready) 직후: Measure Owner에게 상태 변경 알림 적재
        measureCreatedStatusChangeAlarmNotifyUseCase.notify(
                MeasureCreatedStatusChangeAlarmNotifyCommand.builder()
                        .nodeBusinessId(request.getBusinessId())
                        .nodeMeasureId(nodeMeasureId)
                        .measureTrackingId(trackingId)
                        .measureName(request.getName())
                        .measureOwnerId(String.valueOf(request.getMeasureOwnerId()))
                        .nodePathContext(nodePathQueryPort.findMeasurePath(nodeMeasureId).orElse(null))
                        .build());

        return nodeMeasureId;
    }

    private void validateRequiredFields(CreateNodeMeasureRequest request) {
        if (request == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        if (request.getBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        if (request.getMeasureOwnerId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    private void validateDuplicateMeasureName(CreateNodeMeasureRequest request) {
        if (nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(request.getInitiativeId(), request.getName())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }
    }

    private void resolveInitiativeContext(CreateNodeMeasureRequest request) {
        if (request.getInitiativeId() == null) {
            prepareContextWhenInitiativeNull(request);
            return;
        }

        validateContextWhenInitiativePresent(request);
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

    /** Initiative에 배정된 PMO/리더/컨트롤러/코치를 Measure 생성 요청에 반영 (measureOwnerId는 요청값 유지) */
    private void applyInitiativeStaffingToRequest(CreateNodeMeasureRequest request) {
        InitiativeOwnerContextDto ownerContext = initiativeOwnerContextQueryUseCase.getOwnerContext(
                request.getInitiativeId());
        request.setPmoId(ownerContext.getPmoId());
        request.setModuleLeaderId(ownerContext.getModuleLeaderId());
        request.setModuleControllerId(ownerContext.getModuleControllerId());
        request.setBoardCoachId(ownerContext.getBoardCoachId());
    }
}
