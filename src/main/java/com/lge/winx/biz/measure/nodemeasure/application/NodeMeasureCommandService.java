package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.biz.alarm.application.dto.MeasureCreatedStatusChangeAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.MeasureCreatedStatusChangeAlarmNotifyUseCase;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeOwnerContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePathQueryPort;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.TrackingIdGenerator;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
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

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;
    private final TrackingIdGenerator trackingIdGenerator;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final InitiativeOwnerContextQueryUseCase initiativeOwnerContextQueryUseCase;
    private final NodePathQueryPort nodePathQueryPort;
    private final MeasureCreatedStatusChangeAlarmNotifyUseCase measureCreatedStatusChangeAlarmNotifyUseCase;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public Long create(CreateNodeMeasureRequest request) {
        // 1. 현재 로그인 사용자 ID 추출 (ContextInfoUtil)
        String creatorId = ContextInfoUtil.getContextMemberNoToString();

        // 2. 필수값 검증 (name, businessId, measureOwnerId)
        validateRequiredFields(request);

        // 3. 동일 Initiative 내 Measure 이름 중복 검증 → 중복 시 MEASURE_EXIST 예외
        validateDuplicateMeasureName(request);

        // 4. Initiative 컨텍스트 결정 (없으면 TMP Initiative로 배치, 있으면 트리 검증 + staffing 이관)
        boolean initiativeIdFromClient = request.getInitiativeId() != null;
        resolveInitiativeContext(request);
        if (initiativeIdFromClient) {
            applyInitiativeStaffingToRequest(request);
        }

        // 5. TrackingIdGenerator.generate() → 고유 trackingId 생성
        String trackingId = trackingIdGenerator.generate();

        NodeMeasureCreateCommand command = NodeMeasureCreateCommand.of(
                request,
                trackingId,
                INIT_MEASURE_LEVEL_CODE.getCode(),
                INIT_MEASURE_STATUS_CODE.getCode()
        );

        // 6. UserExistenceUseCase.findById() → Owner의 departmentCode, legalEntityCode 조회
        var measureOwner = userExistenceUseCase.findById(request.getMeasureOwnerId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
        command.setDepartmentCode(measureOwner.getDepartmentCode());
        command.setLegalEntityCode(measureOwner.getLegalEntityCode());

        // 7. NodeMeasureCommandPort.save() → Measure 저장 (초기 level=IL0, status=Ready)
        Long nodeMeasureId = nodeMeasureCommandPort.save(command, creatorId);

        // 8. MeasureUnifiedLogUseCase.createMeasureLog() → 생성 이력 + 통합 로그 적재
        InitiativeContextDto initiativeContext = initiativeContextQueryPort.findContextByInitiativeId(request.getInitiativeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
        Long moduleId = initiativeContext.getModuleId();
        measureUnifiedLogUseCase.createMeasureLog(nodeMeasureId, moduleId, creatorId);

        // 9. MeasureCreatedStatusChangeAlarmNotifyUseCase.notify() → Measure Owner 알림 적재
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
