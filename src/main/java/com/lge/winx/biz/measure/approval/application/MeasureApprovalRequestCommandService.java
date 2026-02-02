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
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalRequestCommandUseCase;
import com.lge.winx.biz.measure.approval.application.port.RegisterMeasurePort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasurePlanCommandPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;

import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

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
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;
    private final MeasurePlanCommandPort measurePlanCommandPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    // TODO : 추후 형두 선임님 PORT 호출 예정
    private final RegisterMeasurePort registerMeasurePort;

    /** Measure 폐기(drop) 승인 요청 — 추후 구현 */
    @Override
    public void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request) {

    }

    /**
     * IDENTIFICATION→PLAN(IL1) 승인 요청: 승인 요청 → (measure 등록) → 승인 요청 처리. from 00(IDENTIFICATION) → to 01(PLAN).
     */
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
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(nodeMeasureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 nodeMeasureId={}", nodeMeasureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }
        String fromMeasureLevelCode = measureDto.getMeasureLevelCode() != null ? measureDto.getMeasureLevelCode() :
                                      MeasureLevelCode.IDENTIFICATION.getCode();
        String toMeasureLevelCode = MeasureLevelCode.PLAN.getCode();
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
        approvalHistoryLogService.recordLevelUpRequestHistoryAndLog(
                measureApprovalId, measureApproverId, nodeMeasureId, fromMeasureLevelCode, request.getComment());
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

    /**
     * PLAN→IMPLEMENTATION(IL2) 승인 요청 — 상세 계획 GATE. from 01(PLAN) → to 02(IMPLEMENTATION).
     * measure 존재 확인 → plan/첨부파일 MEASURE 쪽 저장 → measure_approval/measure_level_approval → measure_approver(1차=Controller) → history/log/update_time.
     */
    @Override
    public void createPlanApprovalRequest(CreatePlanApprovalRequest request, List<MultipartFile> docList) {
        Long measureId = request.getMeasureId();
        // 1. measure 존재 확인
        NodeMeasureDto measure = measureLevelCodeQueryPort.getNodeMeasureById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));

        // 2. measure의 레벨 확인 후 해당 승인 단계에 있는 measure인지 검증
        String fromMeasureLevelCode = measure.getMeasureLevelCode() != null
                ? measure.getMeasureLevelCode()
                : MeasureLevelCode.IDENTIFICATION.getCode();
        String toMeasureLevelCode = MeasureLevelCode.IMPLEMENTATION.getCode();
        // PLAN→IMPLEMENTATION(IL2) 승인 요청은 measure가 01(PLAN)일 때만 가능
        if (!MeasureLevelCode.PLAN.getCode().equals(fromMeasureLevelCode)) {
            log.error("PLAN→IMPLEMENTATION 승인 요청 불가: measure 레벨 불일치 measureId={} fromLevel={} (01 PLAN 필요)", measureId, fromMeasureLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH);
        }
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(measureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 measureId={}", measureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }

        // 2. measure plan, task plan, potential plan, 첨부파일 저장 → MEASURE 쪽 위임
        measurePlanCommandPort.savePlanForApprovalRequest(measureId, request, docList);


        String userId = ContextInfoUtil.getContextUser().id();

        // 3. measure_approval, measure_level_approval INSERT
        Long measureApprovalId = createLevelUpApprovalRequest(userId, measureId, fromMeasureLevelCode,
                toMeasureLevelCode, request.getComment());

        // 4. measure_approver INSERT (IL2 1차 승인자 = Controller)
        Long firstApproverId = LevelApprovalProcess.IL2.getNextApproverId(measure, 0)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED));
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, firstApproverId, 1);

        // 5. measure_approval_history, measure_log, node_measure_update_time
        approvalHistoryLogService.recordLevelUpRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measureId, fromMeasureLevelCode, request.getComment());
        measureUpdateTimePort.updateTime(measureId);
    }

    /** IMPLEMENTATION→REALIZATION(IL3) 승인 요청 — 구현 GATE. measure가 02(IMPLEMENTATION)일 때만 요청 가능. */
    @Override
    public void createImplementationApprovalRequest(CreateImplementationApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasureDto measure = measureLevelCodeQueryPort.getNodeMeasureById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        String fromMeasureLevelCode = measure.getMeasureLevelCode() != null
                ? measure.getMeasureLevelCode()
                : MeasureLevelCode.IDENTIFICATION.getCode();
        if (!MeasureLevelCode.IMPLEMENTATION.getCode().equals(fromMeasureLevelCode)) {
            log.error("IMPLEMENTATION→REALIZATION 승인 요청 불가: measure 레벨 불일치 measureId={} fromLevel={} (02 IMPLEMENTATION 필요)", measureId, fromMeasureLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH);
        }
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(measureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 measureId={}", measureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }
        String userId = ContextInfoUtil.getContextUser().id();
        createLevelUpApprovalRequest(userId, measureId, fromMeasureLevelCode,
                MeasureLevelCode.REALIZATION.getCode(), request.getComment());
    }

    /** REALIZATION→REALIZATION_APPROVED(IL4) 승인 요청 — 실현 GATE. measure가 03(REALIZATION)일 때만 요청 가능. */
    @Override
    public void createRealizationApprovalRequest(CreateRealizationApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasureDto measure = measureLevelCodeQueryPort.getNodeMeasureById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        String fromMeasureLevelCode = measure.getMeasureLevelCode() != null
                ? measure.getMeasureLevelCode()
                : MeasureLevelCode.IDENTIFICATION.getCode();
        if (!MeasureLevelCode.REALIZATION.getCode().equals(fromMeasureLevelCode)) {
            log.error("REALIZATION→REALIZATION_APPROVED 승인 요청 불가: measure 레벨 불일치 measureId={} fromLevel={} (03 REALIZATION 필요)", measureId, fromMeasureLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH);
        }
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(measureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 measureId={}", measureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }
        String userId = ContextInfoUtil.getContextUser().id();
        createLevelUpApprovalRequest(userId, measureId, fromMeasureLevelCode,
                MeasureLevelCode.REALIZATION_APPROVED.getCode(), request.getComment());
    }

    /**
     * 레벨 상향 승인 요청: measure_approval, measure_level_approval INSERT.
     *
     * @return measure_approval.id (IL1/IL2에서 measure_approver, measure_approval_history, measure_log 연계용)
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

    /** Measure 권한(Owner) 이관 승인 요청 — 추후 구현 */
    @Override
    public void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request) {

    }
}
