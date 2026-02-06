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
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;

import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인 요청 생성 (RequestCommand).
 * approval_type_code: 00-레벨상향, 01-DROP, 02-권한이관 (com_code).
 * 레벨 상향(00→01, 01→02, 02→03, 03→04) 흐름: approval_sequence_level1~4.mermaid 기준,
 * 1) 이중 요청 방지 2) measureValidationUseCase.validateCompleteness(measureId, fromLevel) 호출(레벨·정보값 검증) 3) Persistence(measure_approval, measure_level_approval 등).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalRequestCommandService implements MeasureApprovalRequestCommandUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final NodeMeasureQueryPort measureQueryPort;
    private final NodeMeasureValidationUseCase measureValidationUseCase;
    private final UserBusinessQueryPort userBusinessQueryPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;

    /**
     * Measure 폐기(drop) 승인 요청. approval_sequence_drop.mermaid 기준.
     * 권한: Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능. 승인자는 measure.pmoId.
     *
     * @return measureId(NodeMeasureResponse)
     */
    @Override
    public NodeMeasureResponse createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request) {
        Long measureId = request.getMeasureId();
        String requesterId = ContextInfoUtil.getContextUser().id();
        // 메저 확인 (measureQueryPort → NodeMeasure 엔티티로 처리)
        NodeMeasure measure = measureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        validateMeasureDropRequestPermission(measure);


        Long pmoId = measure.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }
        // db 등록
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measure.getId())
                .approvalTypeCode(ComApprovalTypeCode.DROP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(measure.getMeasureLevelCode())
                .requesterId(requesterId)
                .requestDate(AppClock.nowDateTime())
                .comment(request.getDropReason())
                .requestCount(0)
                .regId(requesterId)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createDropDetail(measureApprovalId, request.getDropReason());

        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);
        approvalHistoryLogService.recordDropRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(),
                request.getDropReason());
        measureUpdateTimePort.updateTime(measure.getId());

        return toNodeMeasureResponse(measure);
    }

    /**
     * IDENTIFICATION→PLAN(IL1) 승인 요청. approval_sequence_level1.mermaid 기준.
     * 흐름: 1) 이중 요청 방지 2) Port에 레벨 상승 정보값 확인 요청 (measure 조회·정보값·MEASURE LEVEL=00 검증) 3) 승인 요청 데이터 반영.
     * req: measure_id, comment만 전달. 반환: measureId(NodeMeasureResponse).
     */
    @Override
    public NodeMeasureResponse createIdentificationApprovalRequest(CreateIdentificationApprovalRequest request) {
        Long measureId = request.getNodeMeasureId();
        NodeMeasureDto measure = executeLevelUpApprovalRequest(measureId,
                MeasureLevelCode.IL0.getCode(),
                MeasureLevelCode.IL1.getCode(),
                LevelApprovalProcess.IL1,
                request.getComment());
        return toNodeMeasureResponse(measure);
    }

    /**
     * application 레이어 NodeMeasureDto → API 레이어 NodeMeasureResponse (measureId 반환용)
     */
    private NodeMeasureResponse toNodeMeasureResponse(NodeMeasureDto dto) {
        return NodeMeasureResponse.builder()
                .nodeMeasureId(dto != null ? dto.getId() : null)
                .build();
    }

    /** NodeMeasure 엔티티 → NodeMeasureResponse (드롭/권한이관 등 measureQueryPort 사용 시) */
    private NodeMeasureResponse toNodeMeasureResponse(NodeMeasure measure) {
        return NodeMeasureResponse.builder()
                .nodeMeasureId(measure != null ? measure.getId() : null)
                .build();
    }

    /**
     * PLAN→IMPLEMENTATION(IL2) 승인 요청 — 상세 계획 GATE. approval_sequence_level2.mermaid 기준.
     * 흐름: 1) 이중 요청 방지 2) Port에 레벨 상승 정보값 확인 요청 (measure 조회·정보값·MEASURE LEVEL=01 검증) 3) 승인 요청 데이터 반영.
     * req: measure_id, comment만 전달. from 01(PLAN) → to 02(IMPLEMENTATION). 반환: measureId(NodeMeasureResponse).
     */
    @Override
    public NodeMeasureResponse createPlanApprovalRequest(CreatePlanApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasureDto measure = executeLevelUpApprovalRequest(measureId,
                MeasureLevelCode.IL1.getCode(),
                MeasureLevelCode.IL2.getCode(),
                LevelApprovalProcess.IL2,
                request.getComment());
        return toNodeMeasureResponse(measure);
    }

    /**
     * IMPLEMENTATION→REALIZATION(IL3) 승인 요청 — 구현 GATE. approval_sequence_level3.mermaid 기준.
     * 흐름: 1) 이중 요청 방지 2) Port에 레벨 상승 정보값 확인 요청 (measure 조회·정보값·MEASURE LEVEL=02 검증) 3) 승인 요청 데이터 반영.
     * req: measure_id, comment만 전달. from 02(IMPLEMENTATION) → to 03(REALIZATION). 반환: measureId(NodeMeasureResponse).
     */
    @Override
    public NodeMeasureResponse createImplementationApprovalRequest(CreateImplementationApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasureDto measure = executeLevelUpApprovalRequest(measureId,
                MeasureLevelCode.IL2.getCode(),
                MeasureLevelCode.IL3.getCode(),
                LevelApprovalProcess.IL3,
                request.getComment());
        return toNodeMeasureResponse(measure);
    }

    /**
     * REALIZATION→REALIZATION_APPROVED(IL4) 승인 요청 — 실현 GATE. approval_sequence_level4.mermaid 기준.
     * 흐름: 1) 이중 요청 방지 2) Port에 레벨 상승 정보값 확인 요청 (measure 조회·정보값·MEASURE LEVEL=03 검증) 3) 승인 요청 데이터 반영.
     * req: measure_id, comment만 전달. from 03(REALIZATION) → to 04(REALIZATION_APPROVED). 반환: measureId(NodeMeasureResponse).
     */
    @Override
    public NodeMeasureResponse createRealizationApprovalRequest(CreateRealizationApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasureDto measure = executeLevelUpApprovalRequest(measureId,
                MeasureLevelCode.IL3.getCode(),
                MeasureLevelCode.IL4.getCode(),
                LevelApprovalProcess.IL4,
                request.getComment());
        return toNodeMeasureResponse(measure);
    }

    /**
     * 레벨 상향 승인 요청 공통 처리. approval_sequence_level1~4.mermaid 기준.
     * 1) 이중 요청 방지 2) Port getMeasureIfEligibleForLevelUp(measureId, fromLevel) 3) measure_approval·measure_level_approval INSERT
     * 4) measure_approver INSERT 5) history·log·updateTime 반영.
     * 각 레벨별 API 메서드에서 from/to/approvalProcess만 넘겨 호출. 레벨별 분기·추가 로직은 API 메서드에 둠.
     *
     * @return eligibility 검증 통과한 measure (응답·추가 로직용)
     */
    private NodeMeasureDto executeLevelUpApprovalRequest(Long measureId, String fromMeasureLevelCode,
                                                         String toMeasureLevelCode, LevelApprovalProcess approvalProcess,
                                                         String comment) {
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(measureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 measureId={}", measureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }
        NodeMeasure measure = measureValidationUseCase.validateCompleteness(measureId, fromMeasureLevelCode);
        NodeMeasureDto measureDto = toNodeMeasureDto(measure);
        validateLevelUpApprovalRequestPermission(measureDto);
        String userId = ContextInfoUtil.getContextUser().id();
        // 승인요청 / 승인자 테이블 등록
        Long measureApprovalId = createLevelUpApprovalRequest(userId, measureId, measure.getMeasureLevelCode(),
                toMeasureLevelCode, comment);
        Long firstApproverId = approvalProcess.getNextApproverId(measureDto, 0)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED));
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, firstApproverId, 1);
        // 로그 찍기
        approvalHistoryLogService.recordLevelUpRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measureId, measure.getMeasureLevelCode(), comment);
        measureUpdateTimePort.updateTime(measureId);
        return measureDto;
    }

    /** NodeMeasure 엔티티 → NodeMeasureDto (레벨 상향 승인 요청 흐름에서 필요한 필드만 매핑) */
    private static NodeMeasureDto toNodeMeasureDto(NodeMeasure e) {
        if (e == null) return null;
        return NodeMeasureDto.builder()
                .id(e.getId())
                .nodeBusinessId(e.getNodeBusinessId())
                .measureLevelCode(e.getMeasureLevelCode())
                .measureOwnerId(e.getMeasureOwnerId())
                .pmoId(e.getPmoId())
                .moduleControllerId(e.getModuleControllerId())
                .moduleLeaderId(e.getModuleLeaderId())
                .boardCoachId(e.getBoardCoachId())
                .build();
    }

    /**
     * 레벨 상향 승인 요청 권한 검증: Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능.
     */
    private void validateLevelUpApprovalRequestPermission(NodeMeasureDto measure) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdminOfBusiness = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdminOfBusiness) {
                return;
            }
        }
        log.warn("승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }

    /**
     * 권한 이관 승인 요청 권한 검증: Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능.
     * measure_owner_transfer 전용. (NodeMeasure 엔티티 사용)
     */
    private void validateMeasureOwnerTransferRequestPermission(NodeMeasure measure) {
        String levelCode = measure.getMeasureLevelCode();
        if (MeasureLevelCode.IL0.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            log.warn("권한 이관 승인 요청 불가: measure 레벨이 IL0 또는 IL4임 measureId={}, measureLevelCode={}", measure.getId(), levelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_OWNER_TRANSFER_NOT_ALLOWED_FOR_LEVEL);
        }
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdminOfBusiness = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdminOfBusiness) {
                return;
            }
        }
        log.warn("권한 이관 승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }

    /**
     * IL0 / IL4 레벨에서는 신청할 수 없음 
     * 드롭 승인 요청 권한 검증: Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능.
     * measure_drop 전용. (NodeMeasure 엔티티 사용)
     */
    private void validateMeasureDropRequestPermission(NodeMeasure measure) {
        String levelCode = measure.getMeasureLevelCode();
        if (MeasureLevelCode.IL0.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            log.warn("드롭 승인 요청 불가: measure 레벨이 IL0 또는 IL4임 measureId={}, measureLevelCode={}", measure.getId(), levelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DROP_NOT_ALLOWED_FOR_LEVEL);
        }
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdminOfBusiness = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdminOfBusiness) {
                return;
            }
        }
        log.warn("드롭 승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }


    /**
     * 레벨 상향 승인 요청 공통: measure_approval INSERT 후 measure_level_approval INSERT (from/to 레벨).
     * IL1/IL2에서는 반환 measure_approval.id 로 measure_approver, measure_approval_history, measure_log 연계.
     *
     * @return measure_approval.id
     */
    private Long createLevelUpApprovalRequest(String requester, Long measureId, String fromMeasureLevelCode,
                                              String toMeasureLevelCode, String comment) {
        log.info("승인요청 로그: requesterId={} nodeMeasureId={}, fromMeasureLevelCode={}, toMeasureLevelCode={}", requester,
                 measureId, fromMeasureLevelCode, toMeasureLevelCode);
        // 재승인 요청 횟수: 동일 measure·from 레벨 기준 기존 요청 건수 (0=첫 요청, 1=첫 재요청, …)
        int requestCount = levelUpQueryPort.countLevelUpApprovalRequestsByNodeMeasureIdAndFromLevel(measureId, fromMeasureLevelCode);
        // measure_approval INSERT (레벨상향 요청, 승인 요청 당시 Level 저장)
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measureId)
                .approvalTypeCode(ComApprovalTypeCode.LEVEL_UP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(fromMeasureLevelCode)
                .requesterId(requester)
                .requestDate(AppClock.nowDateTime())
                .comment(comment)
                .requestCount(requestCount)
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

    /**
     * Measure 권한(Owner) 이관 승인 요청. approval_sequence_transfer_owner.mermaid 기준.
     * measure_id_list를 for로 돌리며 단일 건 처리. (나중에 단일 건 API 추가 시 내부 메서드만 재사용하면 됨)
     */
    @Override
    public void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request) {
        String requesterId = ContextInfoUtil.getContextUser().id();
        for (Long measureId : request.getMeasureIdList()) {
            processSingleMeasureOwnerTransferRequest(measureId, request, requesterId);
        }
    }

    /**
     * 단일 Measure에 대한 권한 이관 승인 요청.
     * 1단계: 조회 + 권한 검증. 2~3단계: measure_approval + measure_owner_transfer_approval. 4단계: measure_approver + history + log.
     */
    private void processSingleMeasureOwnerTransferRequest(Long measureId,
                                                         CreateMeasureOwnerTransferApprovalRequest request,
                                                         String requesterId) {
        // 메저 검증 (measureQueryPort → NodeMeasure 엔티티로 처리)
        NodeMeasure measure = measureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        validateMeasureOwnerTransferRequestPermission(measure);

        Long pmoId = measure.getPmoId();

        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }

        // approval 등록
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measure.getId())
                .approvalTypeCode(ComApprovalTypeCode.PERMISSION_TRANSFER.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(measure.getMeasureLevelCode())
                .requesterId(requesterId)
                .requestDate(AppClock.nowDateTime())
                .comment(request.getComment())
                .requestCount(0)
                .regId(requesterId)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createOwnerTransferDetail(
                measureApprovalId,
                measure.getMeasureOwnerId(),
                request.getToOwnerId(),
                request.getComment());

        // approver 등록
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);
        // 히스토리 및 로그 등록
        approvalHistoryLogService.recordOwnerTransferRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), request.getComment());
        measureUpdateTimePort.updateTime(measure.getId());
    }
}
