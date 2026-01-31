package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateImplementationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateRealizationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalRequestCommandUseCase;
import com.lge.winx.biz.measure.approval.application.port.RegisterMeasurePort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.MeasureLogTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;

import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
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
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    // TODO : 추후 형두 선임님 PORT 호출 예정
    private final RegisterMeasurePort registerMeasurePort;

    @Override
    public void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request) {

    }

    /**
     * IDENTIFICATION(IL1) 승인 요청: 승인 요청 → (measure 등록) → 승인 요청 처리
    * */
    @Override
    public NodeMeasureResponse createIdentificationApprovalRequest(CreateIdentificationApprovalRequest request) {
        NodeMeasureDto measureDto;
        // 1.1 기존 존재
        if (request.getNodeMeasureId() != null) {
            measureDto = measureLevelCodeQueryPort.getNodeMeasureById(request.getNodeMeasureId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        } else {
            // 1.2 신규존재
            measureDto = registerMeasurePort.registerMeasureForIdentification(request);
        }
        // 3. 승인 요청 처리
        Long nodeMeasureId = measureDto.getId();
        String fromMeasureLevelCode = measureDto.getMeasureLevelCode() != null ? measureDto.getMeasureLevelCode() :
                                      MeasureLevelCode.STARTED.getCode();
        String toMeasureLevelCode = MeasureLevelCode.IDENTIFICATION.getCode();
        String userId = ContextInfoUtil.getContextUser().id();

        // 4. 승인 요청 기록 처리: measure_approval, measure_level_approval INSERT
        Long measureApprovalId = createLevelUpApprovalRequest(userId, nodeMeasureId, fromMeasureLevelCode,
                                                              toMeasureLevelCode, request.getComment());

        // 5. 승인자에게 요청 처리:measure_approver INSERT (PMO에게 요청)
        Long pmoId = measureDto.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }
        // 승인자 등록 measure_approver
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);


        // 6. 승인 히스토리 && 로그 기록 (measure_approval_history, measure_log), node_measure_update_time
        approvalHistoryLogService.recordHistoryAndLog(
                measureApprovalId, measureApproverId, nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.REQUEST.getCode(),
                toMeasureLevelCode, ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_REQUEST.getCode(), request.getComment());
        measureUpdateTimePort.updateTime(nodeMeasureId);

        return toNodeMeasureResponse(measureDto);
    }

    /**
     * application/port 레이어 DTO → API 레이어 Response
     */
    private NodeMeasureResponse toNodeMeasureResponse(NodeMeasureDto dto) {
        return NodeMeasureResponse.builder()
                .nodeMeasureId(dto.getId())
                .build();
    }

    @Override
    public void createPlanApprovalRequest(CreatePlanApprovalRequest request) {
        String fromMeasureLevelCode = measureLevelCodeQueryPort.getNodeMeasureById(request.getMeasureId())
                .map(m -> m.getMeasureLevelCode() != null ? m.getMeasureLevelCode() :
                          MeasureLevelCode.STARTED.getCode())
                .orElse(MeasureLevelCode.STARTED.getCode());
        String userId = ContextInfoUtil.getContextUser().id();
        createLevelUpApprovalRequest(userId, request.getMeasureId(), fromMeasureLevelCode,
                                     MeasureLevelCode.PLAN.getCode(), request.getComment()); // IL2: PLAN
    }

    @Override
    public void createImplementationApprovalRequest(CreateImplementationApprovalRequest request) {
        String fromMeasureLevelCode = measureLevelCodeQueryPort.getNodeMeasureById(request.getMeasureId())
                .map(m -> m.getMeasureLevelCode() != null ? m.getMeasureLevelCode() :
                          MeasureLevelCode.STARTED.getCode())
                .orElse(MeasureLevelCode.STARTED.getCode());
        String userId = ContextInfoUtil.getContextUser().id();
        createLevelUpApprovalRequest(userId, request.getMeasureId(), fromMeasureLevelCode,
                                     MeasureLevelCode.IMPLEMENTATION.getCode(), request.getComment());
    }

    @Override
    public void createRealizationApprovalRequest(CreateRealizationApprovalRequest request) {
        String fromMeasureLevelCode = measureLevelCodeQueryPort.getNodeMeasureById(request.getMeasureId())
                .map(m -> m.getMeasureLevelCode() != null ? m.getMeasureLevelCode() :
                          MeasureLevelCode.STARTED.getCode())
                .orElse(MeasureLevelCode.STARTED.getCode());
        String userId = ContextInfoUtil.getContextUser().id();
        createLevelUpApprovalRequest(userId, request.getMeasureId(), fromMeasureLevelCode,
                                     MeasureLevelCode.REALIZATION.getCode(), request.getComment());
    }

    /**
     * 레벨 상향 승인 요청: measure_approval, measure_level_approval INSERT.
     *
     * @return measure_approval.id (IL1에서 measure_approver, measure_approval_history, measure_log 연계용)
     */
    private Long createLevelUpApprovalRequest(String requester, Long measureId, String fromMeasureLevelCode,
                                              String toMeasureLevelCode, String comment) {
        log.info("승인요청 로그: requesterId={} nodeMeasureId={}, fromMeasureLevelCode={}, toMeasureLevelCode={}", requester,
                 measureId, fromMeasureLevelCode, toMeasureLevelCode);
        // measure_approval INSERT (레벨상향 요청)
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measureId)
                .approvalTypeCode(ComApprovalTypeCode.LEVEL_UP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .requesterId(requester)
                .requestDate(AppClock.nowDateTime())
                .comment(comment)
                .regId(requester)
                .build();
        // measure_approval insert
        Long measureApprovalId = measureApprovalCommandPort.create(command);

        // measure_level_approval INSERT (from/to 레벨 상세)
        measureApprovalCommandPort.createLevelApprovalDetail(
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
