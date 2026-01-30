package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL2Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL3Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL4Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalRequestCommandUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.GetMeasureLevelCodePort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.time.LocalDateTime;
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

    private static final String DEFAULT_REQUESTER_ID = "SYSTEM";

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final GetMeasureLevelCodePort getMeasureLevelCodePort;

    @Override
    public void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request) {

    }

    @Override
    public void createMeasureLevelUpIL1ApprovalRequest(CreateMeasureLevelUpIL1Request request) {
        Long nodeMeasureId = getMeasureLevelCodePort.getNodeMeasureIdByInitiativeId(request.getNodeInitiativeId())
                .orElseThrow(() -> new IllegalArgumentException("No measure found for nodeInitiativeId: " + request.getNodeInitiativeId()));
        createLevelUpApprovalRequest(nodeMeasureId, MeasureLevelCode.IDENTIFICATION.getCode(), request.getComment());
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

    private void createLevelUpApprovalRequest(Long measureId, String toMeasureLevelCode, String comment) {
        // 목표 레벨 코드 검증 (measure_level.code)
        MeasureLevelCode.fromCode(toMeasureLevelCode);

        // 현재 Measure 레벨 (from), 없으면 00 STARTED
        String fromMeasureLevelCode = getMeasureLevelCodePort
                .getMeasureLevelCodeByNodeMeasureId(measureId)
                .orElse(MeasureLevelCode.STARTED.getCode());

        // measure_approval INSERT (레벨상향 요청)
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measureId)
                .approvalTypeCode(ComApprovalTypeCode.LEVEL_UP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .requesterId(DEFAULT_REQUESTER_ID)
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
    }

    @Override
    public void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request) {

    }
}
