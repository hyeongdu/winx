package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL2Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL3Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL4Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalRequestCommandUseCase;
import com.lge.winx.biz.measure.approval.application.port.RegisterMeasurePort;
import com.lge.winx.biz.measure.approval.persistence.port.GetMeasureLevelCodePort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.MeasureLogTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import java.time.LocalDateTime;
import java.util.Optional;

import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인 요청 생성 (RequestCommand)
 * approval_type_code: 00-레벨상향, 01-DROP, 02-권한이관 (com_code)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalRequestCommandService implements MeasureApprovalRequestCommandUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final GetMeasureLevelCodePort getMeasureLevelCodePort;
    // TODO : 추후 형두 선임님 PORT 호출 예정
    private final RegisterMeasurePort registerMeasurePort;

    @Override
    public void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request) {

    }

    @Override
    public NodeMeasureResponse createMeasureLevelUpIL1ApprovalRequest(CreateMeasureLevelUpIL1Request request) {
        // 2. measure 최초 등록 (measure usecase 호출 — RegisterMeasurePort Adapter, 다른 개발자 구현)
        NodeMeasureDto measureDto = registerMeasurePort.registerMeasureForIL1(request);
        // 3. measure usecase 반환값 수신 — measure 등록 시, 에러 처리는 measure쪽에서 throw exception 던질 예정
        Long nodeMeasureId = measureDto.getId();
        String toMeasureLevelCode = MeasureLevelCode.IDENTIFICATION.getCode();
        // 4. 승인 요청 처리: measure_approval, measure_level_approval INSERT
        Long measureApprovalId = createLevelUpApprovalRequest(nodeMeasureId, toMeasureLevelCode, request.getComment());
        // measure_approver INSERT (PMO에게 요청), measure_approval_history, measure_log
        Long pmoId = measureDto.getPmoId();
        if (pmoId == null) {
            throw new IllegalArgumentException("PMO ID is required for IL1 approval request");
        }
        LocalDateTime requestedAt = LocalDateTime.now();
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(
                measureApprovalId, pmoId, 1, requestedAt);
        Long historyId = measureApprovalCommandPort.saveApprovalHistoryForRequest(
                measureApprovalId, measureApproverId, nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.REQUEST.getCode());
        measureApprovalCommandPort.saveMeasureLogForApprovalRequest(
                nodeMeasureId, toMeasureLevelCode,
                ComMeasureLogTargetCode.APPROVAL.getCode(), MeasureLogTypeCode.LEVEL_UP_REQUEST.getCode(),
                historyId);
        // 5. measure usecase에서 반환받은 DTO 중 필요한 데이터만 API용 Response로 변환하여 반환
        return toNodeMeasureResponse(measureDto);
    }

    /** application/port 레이어 DTO → API 레이어 Response */
    private NodeMeasureResponse toNodeMeasureResponse(NodeMeasureDto dto) {
        return NodeMeasureResponse.builder()
                .id(dto.getId())
                .nodeBusinessId(dto.getNodeBusinessId())
                .trackingId(dto.getTrackingId())
                .name(dto.getName())
                .description(dto.getDescription())
                .measureLevelCode(dto.getMeasureLevelCode())
                .nodeInitiativeId(dto.getNodeInitiativeId())
                .measureTypeCode(dto.getMeasureTypeCode())
                .measureLegalEntityCode(dto.getMeasureLegalEntityCode())
                .measureCostCenterCode(dto.getMeasureCostCenterCode())
                .measureAccountCode(dto.getMeasureAccountCode())
                .measureOwnerId(dto.getMeasureOwnerId())
                .pmoId(dto.getPmoId())
                .moduleLeaderId(dto.getModuleLeaderId())
                .moduleControllerId(dto.getModuleControllerId())
                .boardCoachId(dto.getBoardCoachId())
                .measureStatusCode(dto.getMeasureStatusCode())
                .measureFrequencyCode(dto.getMeasureFrequencyCode())
                .measureCustomizedCode(dto.getMeasureCustomizedCode())
                .assumptionOfMeasure(dto.getAssumptionOfMeasure())
                .startYear(dto.getStartYear())
                .endYear(dto.getEndYear())
                .isActive(dto.getIsActive())
                .regId(dto.getRegId())
                .regDtm(dto.getRegDtm())
                .updId(dto.getUpdId())
                .updDtm(dto.getUpdDtm())
                .build();
    }

    @Override
    public void createMeasureLevelUpIL2ApprovalRequest(CreateMeasureLevelUpIL2Request request) {
        createLevelUpApprovalRequest(request.getMeasureId(), MeasureLevelCode.DETAILING.getCode(), request.getComment());
    }

    @Override
    public void createMeasureLevelUpIL3ApprovalRequest(CreateMeasureLevelUpIL3Request request) {
        createLevelUpApprovalRequest(request.getMeasureId(), MeasureLevelCode.IMPLEMENTATION.getCode(), request.getComment());
    }

    @Override
    public void createMeasureLevelUpIL4ApprovalRequest(CreateMeasureLevelUpIL4Request request) {
        createLevelUpApprovalRequest(request.getMeasureId(), MeasureLevelCode.REALIZATION.getCode(), request.getComment());
    }

    /**
     * 레벨 상향 승인 요청: measure_approval, measure_level_approval INSERT.
     *
     * @return measure_approval.id (IL1에서 measure_approver, measure_approval_history, measure_log 연계용)
     */
    private Long createLevelUpApprovalRequest(Long measureId, String toMeasureLevelCode, String comment) {
        String userId = ContextInfoUtil.getContextUser().id();

        // 현재 Measure 레벨 (from), 없으면 00 STARTED
        String fromMeasureLevelCode = getMeasureLevelCodePort
                .getMeasureLevelCodeByNodeMeasureId(measureId)
                .orElse(MeasureLevelCode.STARTED.getCode());

        // measure_approval INSERT (레벨상향 요청)
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measureId)
                .approvalTypeCode(ComApprovalTypeCode.LEVEL_UP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .requesterId(userId)
                .requestDate(LocalDateTime.now())
                .comment(comment)
                .build();

        Long measureApprovalId = measureApprovalCommandPort.save(command);

        // measure_level_approval INSERT (from/to 레벨 상세)
        measureApprovalCommandPort.saveLevelApprovalDetail(
                measureApprovalId,
                fromMeasureLevelCode,
                toMeasureLevelCode
        );
        return measureApprovalId;
    }

    @Override
    public void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request) {

    }
}
