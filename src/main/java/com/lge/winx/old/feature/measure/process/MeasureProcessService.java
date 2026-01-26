package com.lge.winx.old.feature.measure.process;

import com.lge.winx.old.domain.common.CommonGateRequestStatus;
import com.lge.winx.old.domain.common.CommonGateApproverStatus;
import com.lge.winx.old.domain.common.CommonCostCenter;
import com.lge.winx.old.domain.common.CommonLegalEntity;
import com.lge.winx.old.domain.common.CommonMeasureStatus;
import com.lge.winx.old.domain.common.CommonMeasureCategory;
import com.lge.winx.old.domain.common.CommonPotentialCategory;
import com.lge.winx.old.domain.measure.Measure;
import com.lge.winx.old.domain.measure.Potential;
import com.lge.winx.old.domain.measure.Task;
import com.lge.winx.old.domain.measure.GateRequest;
import com.lge.winx.old.domain.measure.GateApprover;
import com.lge.winx.old.domain.hierarchy.Folder;
import com.lge.winx.old.domain.hierarchy.Initiative;
import com.lge.winx.old.domain.hierarchy.Module;
import com.lge.winx.old.domain.hierarchy.Project;
import com.lge.winx.old.domain.hierarchy.Workstream;
import com.lge.winx.old.domain.user.User;

import com.lge.winx.old.feature.measure.common.dto.MeasureDetailDto;
import com.lge.winx.old.feature.measure.process.dto.UpdateMeasureRequest;

import com.lge.winx.old.feature.measure.common.repository.MeasureRepository;
import com.lge.winx.old.feature.measure.common.repository.PotentialRepository;
import com.lge.winx.old.feature.node.repository.ModuleRepository;
import com.lge.winx.old.feature.folder.repository.FolderRepository;
import com.lge.winx.old.feature.measure.process.repository.GateRequestRepository;
import com.lge.winx.old.feature.measure.process.repository.GateApproverRepository;
import com.lge.winx.old.feature.measure.process.repository.TaskRepository;
import com.lge.winx.old.feature.node.repository.WorkstreamRepository;
import com.lge.winx.old.feature.node.repository.ProjectRepository;
import com.lge.winx.old.feature.node.repository.InitiativeRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonLegalEntityRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonCostCenterRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonMeasureStatusRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonMeasureCategoryRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonPotentialCategoryRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonOhAccountRepository;
import com.lge.winx.old.feature.user.UserRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonGateRequestStatusRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonGateApproverStatusRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonTaskStatusRepository;
import com.lge.winx.old.feature.audit.AuditService;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import com.lge.winx.old.feature.measure.list.MeasureListService;
import com.lge.winx.old.feature.measure.approval.ApprovalService;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureProcessService {

    private final MeasureRepository measureRepository;
    private final ModuleRepository moduleRepository;
    private final WorkstreamRepository workstreamRepository;
    private final ProjectRepository projectRepository;
    private final InitiativeRepository initiativeRepository;
    private final FolderRepository folderRepository;
    private final CommonLegalEntityRepository commonLegalEntityRepository;
    private final CommonCostCenterRepository commonCostCenterRepository;
    private final CommonMeasureStatusRepository commonMeasureStatusRepository;
    private final CommonMeasureCategoryRepository commonMeasureCategoryRepository;
    private final UserRepository userRepository;
    private final ApprovalService approvalService;
    private final GateRequestRepository gateRequestRepository;
    private final GateApproverRepository gateApproverRepository;
    private final CommonGateApproverStatusRepository commonGateApproverStatusRepository;
    private final CommonGateRequestStatusRepository commonGateRequestStatusRepository;
    private final MeasureListService measureListService;
    private final PotentialRepository potentialRepository;
    private final CommonPotentialCategoryRepository commonPotentialCategoryRepository;
    private final CommonOhAccountRepository commonOhAccountRepository;
    private final TaskRepository taskRepository;
    private final CommonTaskStatusRepository commonTaskStatusRepository;
    private final AuditService auditService;

    // Gate Level State Machine
    private Integer getNextStatusCode(Integer currentStatusCode) {
        if (currentStatusCode == 0)
            return 1; // GATE0 -> GATE1
        if (currentStatusCode == 1)
            return 2; // GATE1 -> GATE2
        if (currentStatusCode == 2)
            return 3; // GATE2 -> GATE3
        if (currentStatusCode == 3)
            return 4; // GATE3 -> GATE4
        return null; // Final Stage
    }

    /**
     * Measure 정보 업데이트 (Legal Entity, Cost Center, Status)
     */
    public MeasureDetailDto updateMeasure(Long measureId, UpdateMeasureRequest request, String requesterId,
            String permissionCode) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        // 변경 이력 추적을 위한 변경 전 값 저장
        List<AuditService.ColumnChange> changes = new ArrayList<>();

        // 권한 체크: ADMIN, PMO, 또는 Measure Owner만 업데이트 가능
        boolean isAdminOrPmo = permissionCode != null && ("ADMIN".equalsIgnoreCase(permissionCode) ||
                "ADM".equalsIgnoreCase(permissionCode) ||
                "PMO".equalsIgnoreCase(permissionCode));
        boolean isMeasureOwner = measure.getMeasureOwner() != null && measure.getMeasureOwner().equals(requesterId);

        if (!isAdminOrPmo && !isMeasureOwner) {
            log.warn(
                    "[updateMeasure] Access denied: Measure ID {} is owned by {}, but requester is {} (permissionCode: {})",
                    measureId,
                    measure.getMeasureOwner() != null ? measure.getMeasureOwner() : "null",
                    requesterId,
                    permissionCode);
            throw new RuntimeException("Access Denied: Only ADMIN, PMO, or Measure Owner can update this Measure.");
        }

        // 1. Update Basic Fields
        // Legal Entity
        if (request.getLegalEntityName() != null) {
            Long oldValue = measure.getLegalEntity() != null ? Long.valueOf(measure.getLegalEntity().getId()) : null;
            Long newValue = null;
            if (!request.getLegalEntityName().isEmpty() && !"NOT_APPLICABLE".equals(request.getLegalEntityName())) {
                CommonLegalEntity legalEntity = commonLegalEntityRepository
                        .findByLegalEntityName(request.getLegalEntityName())
                        .orElse(null);
                if (legalEntity != null) {
                    newValue = Long.valueOf(legalEntity.getId());
                }
                measure.setLegalEntity(legalEntity);
            } else if ("NOT_APPLICABLE".equals(request.getLegalEntityName())) {
                measure.setLegalEntity(null);
            }
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("legal_entity_id", oldValue, newValue));
            }
        }

        // Cost Center
        if (request.getCostCenterName() != null) {
            Long oldValue = measure.getCostCenter() != null ? Long.valueOf(measure.getCostCenter().getId()) : null;
            Long newValue = null;
            if (!request.getCostCenterName().isEmpty() && !"NOT_APPLICABLE".equals(request.getCostCenterName())) {
                CommonCostCenter costCenter = commonCostCenterRepository
                        .findByCostCenterName(request.getCostCenterName())
                        .orElse(null);
                if (costCenter != null) {
                    newValue = Long.valueOf(costCenter.getId());
                }
                measure.setCostCenter(costCenter);
            } else if ("NOT_APPLICABLE".equals(request.getCostCenterName())) {
                measure.setCostCenter(null);
            }
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("cost_center_id", oldValue, newValue));
            }
        }

        // Measure Owner
        if (request.getMeasureOwner() != null && !request.getMeasureOwner().trim().isEmpty()) {
            String oldValue = measure.getMeasureOwner();
            String newValue = request.getMeasureOwner().trim();
            if (!newValue.equals(oldValue)) {
                changes.add(new AuditService.ColumnChange("measure_owner", oldValue, newValue));
                measure.setMeasureOwner(newValue);
            }
        }

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            String oldValue = measure.getName();
            String newValue = request.getName().trim();
            if (!newValue.equals(oldValue)) {
                changes.add(new AuditService.ColumnChange("name", oldValue, newValue));
                measure.setName(newValue);
            }
        }

        // Measure Description
        if (request.getDescription() != null) {
            String oldValue = measure.getDescription();
            String newValue = request.getDescription();
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("description", oldValue, newValue));
            }
            measure.setDescription(newValue);
        }

        // Measure Type
        if (request.getMeasureTypeId() != null) {
            Long oldValue = measure.getMeasureType() != null ? Long.valueOf(measure.getMeasureType().getId()) : null;
            Long newValue = null;
            if (request.getMeasureTypeId() == 0) {
                measure.setMeasureType(null);
            } else {
                CommonMeasureCategory measureType = commonMeasureCategoryRepository.findById(request.getMeasureTypeId())
                        .orElseThrow(
                                () -> new RuntimeException("Measure type not found: " + request.getMeasureTypeId()));
                newValue = Long.valueOf(measureType.getId());
                measure.setMeasureType(measureType);
            }
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("measure_type_id", oldValue, newValue));
            }
        }

        // Frequency (VARCHAR로 직접 저장)
        if (request.getFrequency() != null) {
            String oldValue = measure.getFrequency();
            String newValue = request.getFrequency().trim().isEmpty() ? null : request.getFrequency().trim();
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("frequency", oldValue, newValue));
            }
            measure.setFrequency(newValue);
        }

        // OH Account
        if (request.getOhAccountId() != null) {
            Long oldValue = measure.getOhAccount() != null ? Long.valueOf(measure.getOhAccount().getId()) : null;
            Long newValue = null;
            if (request.getOhAccountId() == 0) {
                measure.setOhAccount(null);
            } else {
                com.lge.winx.old.domain.common.CommonOhAccount ohAccount = commonOhAccountRepository.findById(request.getOhAccountId())
                        .orElseThrow(
                                () -> new RuntimeException("OH Account not found: " + request.getOhAccountId()));
                newValue = Long.valueOf(ohAccount.getId());
                measure.setOhAccount(ohAccount);
            }
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("oh_account_id", oldValue, newValue));
            }
        }

        // Included In Financial Planning
        if (request.getIncludedInFinancialPlanning() != null) {
            String oldValue = measure.getIncludedInFinancialPlanning();
            String newValue = request.getIncludedInFinancialPlanning().trim();
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("included_in_financial_planning", oldValue, newValue));
            }
            measure.setIncludedInFinancialPlanning(newValue);
        }

        // Documentation of Assumptions (Measurement Method)
        if (request.getDocumentationOfAssumptions() != null) {
            String oldValue = measure.getDocumentationOfAssumptions();
            String newValue = request.getDocumentationOfAssumptions();
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("documentation_of_assumptions", oldValue, newValue));
            }
            measure.setDocumentationOfAssumptions(newValue);
        }

        // Module Leader - null 값도 명시적으로 처리
        // request에 필드가 포함되어 있으면 (null이든 값이 있든) 업데이트 처리
        if (request.getModuleLeader() != null) {
            String oldValue = measure.getModuleLeaderId();
            String newValue = request.getModuleLeader().trim().isEmpty() ? null : request.getModuleLeader().trim();
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("module_leader_id", oldValue, newValue));
                measure.setModuleLeaderId(newValue);
            }
        }
        // request.getModuleLeader()가 null이면 필드가 요청에 포함되지 않은 것으로 간주하여 업데이트하지 않음

        // PMO - null 값도 명시적으로 처리
        // request에 필드가 포함되어 있으면 (null이든 값이 있든) 업데이트 처리
        if (request.getPmo() != null) {
            String oldValue = measure.getPmoId();
            String requestPmoRaw = request.getPmo();
            String newValue = requestPmoRaw.trim().isEmpty() ? null : requestPmoRaw.trim();
            boolean valuesEqual = java.util.Objects.equals(newValue, oldValue);
            if (!valuesEqual) {
                changes.add(new AuditService.ColumnChange("pmo_id", oldValue, newValue));
                measure.setPmoId(newValue);
            }
        }
        // request.getPmo()가 null이면 필드가 요청에 포함되지 않은 것으로 간주하여 업데이트하지 않음
        
        // Controller - null 값도 명시적으로 처리
        // request에 필드가 포함되어 있으면 (null이든 값이 있든) 업데이트 처리
        if (request.getController() != null) {
            String oldValue = measure.getControllerId();
            String newValue = request.getController().trim().isEmpty() ? null : request.getController().trim();
            if (!java.util.Objects.equals(newValue, oldValue)) {
                changes.add(new AuditService.ColumnChange("controller_id", oldValue, newValue));
                measure.setControllerId(newValue);
            }
        }
        // request.getController()가 null이면 필드가 요청에 포함되지 않은 것으로 간주하여 업데이트하지 않음

        // 1.5 Update Hierarchy (Module, Workstream, Project, Initiative)
        if (request.getInitiativeId() != null) {
            Long oldInitiativeId = measure.getInitiative() != null ? measure.getInitiative().getId() : null;
            Long oldProjectId = measure.getProject() != null ? measure.getProject().getId() : null;
            Long oldWorkstreamId = measure.getWorkstream() != null ? measure.getWorkstream().getId() : null;
            Long oldModuleId = measure.getModule() != null ? measure.getModule().getId() : null;
            
            Initiative initiative = initiativeRepository
                    .findById(request.getInitiativeId())
                    .orElseThrow(() -> new RuntimeException("Initiative not found: " + request.getInitiativeId()));
            Long newInitiativeId = initiative.getId();
            
            measure.setInitiative(initiative);
            measure.setProject(null);
            measure.setWorkstream(null);
            measure.setModule(null);
            
            if (!java.util.Objects.equals(newInitiativeId, oldInitiativeId)) {
                changes.add(new AuditService.ColumnChange("initiative_id", oldInitiativeId, newInitiativeId));
            }
            if (oldProjectId != null) {
                changes.add(new AuditService.ColumnChange("project_id", oldProjectId, null));
            }
            if (oldWorkstreamId != null) {
                changes.add(new AuditService.ColumnChange("workstream_id", oldWorkstreamId, null));
            }
            if (oldModuleId != null) {
                changes.add(new AuditService.ColumnChange("module_id", oldModuleId, null));
            }
        } else if (request.getProjectId() != null) {
            Long oldInitiativeId = measure.getInitiative() != null ? measure.getInitiative().getId() : null;
            Long oldProjectId = measure.getProject() != null ? measure.getProject().getId() : null;
            Long oldWorkstreamId = measure.getWorkstream() != null ? measure.getWorkstream().getId() : null;
            Long oldModuleId = measure.getModule() != null ? measure.getModule().getId() : null;
            
            Project project = projectRepository.findById(request.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Project not found: " + request.getProjectId()));
            Long newProjectId = project.getId();
            
            measure.setProject(project);
            measure.setInitiative(null);
            measure.setWorkstream(null);
            measure.setModule(null);
            
            if (oldInitiativeId != null) {
                changes.add(new AuditService.ColumnChange("initiative_id", oldInitiativeId, null));
            }
            if (!java.util.Objects.equals(newProjectId, oldProjectId)) {
                changes.add(new AuditService.ColumnChange("project_id", oldProjectId, newProjectId));
            }
            if (oldWorkstreamId != null) {
                changes.add(new AuditService.ColumnChange("workstream_id", oldWorkstreamId, null));
            }
            if (oldModuleId != null) {
                changes.add(new AuditService.ColumnChange("module_id", oldModuleId, null));
            }
        } else if (request.getWorkstreamId() != null) {
            Long oldInitiativeId = measure.getInitiative() != null ? measure.getInitiative().getId() : null;
            Long oldProjectId = measure.getProject() != null ? measure.getProject().getId() : null;
            Long oldWorkstreamId = measure.getWorkstream() != null ? measure.getWorkstream().getId() : null;
            Long oldModuleId = measure.getModule() != null ? measure.getModule().getId() : null;
            
            Workstream workstream = workstreamRepository
                    .findById(request.getWorkstreamId())
                    .orElseThrow(() -> new RuntimeException("Workstream not found: " + request.getWorkstreamId()));
            Long newWorkstreamId = workstream.getId();
            
            measure.setWorkstream(workstream);
            measure.setInitiative(null);
            measure.setProject(null);
            measure.setModule(null);
            
            if (oldInitiativeId != null) {
                changes.add(new AuditService.ColumnChange("initiative_id", oldInitiativeId, null));
            }
            if (oldProjectId != null) {
                changes.add(new AuditService.ColumnChange("project_id", oldProjectId, null));
            }
            if (!java.util.Objects.equals(newWorkstreamId, oldWorkstreamId)) {
                changes.add(new AuditService.ColumnChange("workstream_id", oldWorkstreamId, newWorkstreamId));
            }
            if (oldModuleId != null) {
                changes.add(new AuditService.ColumnChange("module_id", oldModuleId, null));
            }
        } else if (request.getModuleId() != null) {
            Long oldInitiativeId = measure.getInitiative() != null ? measure.getInitiative().getId() : null;
            Long oldProjectId = measure.getProject() != null ? measure.getProject().getId() : null;
            Long oldWorkstreamId = measure.getWorkstream() != null ? measure.getWorkstream().getId() : null;
            Long oldModuleId = measure.getModule() != null ? measure.getModule().getId() : null;
            
            Module module = moduleRepository.findById(request.getModuleId())
                    .orElseThrow(() -> new RuntimeException("Module not found: " + request.getModuleId()));
            Long newModuleId = module.getId();
            
            measure.setModule(module);
            measure.setInitiative(null);
            measure.setProject(null);
            measure.setWorkstream(null);
            
            if (oldInitiativeId != null) {
                changes.add(new AuditService.ColumnChange("initiative_id", oldInitiativeId, null));
            }
            if (oldProjectId != null) {
                changes.add(new AuditService.ColumnChange("project_id", oldProjectId, null));
            }
            if (oldWorkstreamId != null) {
                changes.add(new AuditService.ColumnChange("workstream_id", oldWorkstreamId, null));
            }
            if (!java.util.Objects.equals(newModuleId, oldModuleId)) {
                changes.add(new AuditService.ColumnChange("module_id", oldModuleId, newModuleId));
            }
        }

        // Comment 저장
        if (request.getComment() != null && request.getGateLevel() == null) {
            List<GateRequest> requests = gateRequestRepository.findByMeasureIdOrderByRegisteredDateDesc(measureId);
            final Integer currentGateLevel = measure.getGateLevel() != null ? measure.getGateLevel().getStatusCode()
                    : 0;
            Optional<GateRequest> latestRequestOpt = requests.stream()
                    .filter(r -> r.getFromGateCode().equals(currentGateLevel))
                    .findFirst();

            if (latestRequestOpt.isPresent()) {
                GateRequest latestRequest = latestRequestOpt.get();
                if (request.getComment().trim().isEmpty()) {
                    latestRequest.setComment(null);
                } else {
                    latestRequest.setComment(request.getComment().trim());
                }
                gateRequestRepository.save(latestRequest);
                log.info("[DEBUG] Updated comment for existing GateRequest ID: {}", latestRequest.getId());
            }
        }

        // 2. Handle Gate Level / Approval Request
        if (request.getGateLevel() != null) {
            Integer newGateLevel = request.getGateLevel();
            Integer oldGateLevel = measure.getGateLevel() != null ? measure.getGateLevel().getStatusCode() : 0;

            log.info("[DEBUG] ========================================");
            log.info("[DEBUG] updateMeasure - Gate Level Change: {} -> {}", oldGateLevel, newGateLevel);
            log.info("[DEBUG] Measure ID: {}, PMO: {}, Controller: {}", measure.getId(), measure.getPmoId(),
                    measure.getControllerId());
            log.info("[DEBUG] ========================================");

            if (newGateLevel > oldGateLevel) {
                // 승인 요청 (단계 진행)
                Integer expectedNextLevel = getNextStatusCode(oldGateLevel);
                if (expectedNextLevel == null || !newGateLevel.equals(expectedNextLevel)) {
                    log.error("[DEBUG] Invalid gate level transition: {} -> {} (expected: {})",
                            oldGateLevel, newGateLevel, expectedNextLevel);
                    throw new RuntimeException(
                            String.format(
                                    "Invalid gate level transition: %d -> %d (expected: %d). Gate levels must progress sequentially.",
                                    oldGateLevel, newGateLevel, expectedNextLevel));
                }

                // IL0->IL1 승인 요청 시 필수 항목 검증
                if (oldGateLevel == 0 && newGateLevel == 1) {
                    String moduleLeader = request.getModuleLeader() != null ? request.getModuleLeader().trim()
                            : measure.getModuleLeaderId();
                    if (moduleLeader == null || moduleLeader.isEmpty()) {
                        throw new RuntimeException("Module Leader는 필수 입력 항목입니다.");
                    }
                    String controller = request.getController() != null ? request.getController().trim()
                            : measure.getControllerId();
                    if (controller == null || controller.isEmpty()) {
                        throw new RuntimeException("Controller는 필수 입력 항목입니다.");
                    }
                    String pmo = request.getPmo() != null ? request.getPmo().trim() : measure.getPmoId();
                    if (pmo == null || pmo.isEmpty()) {
                        throw new RuntimeException("PMO는 필수 입력 항목입니다.");
                    }
                    String owner = request.getMeasureOwner() != null ? request.getMeasureOwner().trim()
                            : measure.getMeasureOwner();
                    if (owner == null || owner.isEmpty()) {
                        throw new RuntimeException("Owner는 필수 입력 항목입니다.");
                    }
                }

                // GateRequest 생성
                log.info("[DEBUG] Calling saveApprovalHistory - From: {}, To: {}, Requester: {}", oldGateLevel,
                        newGateLevel, requesterId);
                try {
                    GateRequest savedRequest = approvalService.saveApprovalHistory(measure, oldGateLevel,
                            newGateLevel, requesterId,
                            request.getComment());
                    log.info("[DEBUG] saveApprovalHistory completed successfully - GateRequest ID: {}",
                            savedRequest.getId());
                } catch (Exception e) {
                    log.error("[DEBUG] Error in saveApprovalHistory: {}", e.getMessage(), e);
                    throw new RuntimeException("Failed to save approval history: " + e.getMessage(), e);
                }

                log.info("[DEBUG] Approval requested. Gate Level remains {} until approved.", oldGateLevel);

            } else if (newGateLevel.equals(oldGateLevel)) {
                // 승인 요청 취소
                log.info("[DEBUG] Checking for cancellation at level {}", oldGateLevel);
                Measure latestMeasure = measureRepository.findById(measureId)
                        .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));
                Integer latestGateLevel = latestMeasure.getGateLevel() != null
                        ? latestMeasure.getGateLevel().getStatusCode()
                        : 0;

                log.info("[DEBUG] Latest gate level from DB: {}, Requested oldGateLevel: {}", latestGateLevel,
                        oldGateLevel);

                List<GateRequest> requests = gateRequestRepository.findByMeasureIdOrderByRegisteredDateDesc(measureId);
                Optional<GateRequest> latestRequestOpt = requests.stream()
                        .filter(r -> r.getFromGateCode().equals(latestGateLevel))
                        .findFirst();

                if (latestRequestOpt.isPresent()) {
                    GateRequest gateRequest = latestRequestOpt.get();
                    final Long gateRequestId = gateRequest.getId();
                    gateRequest = gateRequestRepository.findById(gateRequestId)
                            .orElseThrow(() -> new RuntimeException("GateRequest not found: " + gateRequestId));

                    int requestStatusCode = gateRequest.getRequestStatus().getStatusCode();
                    List<GateApprover> approvers = gateApproverRepository
                            .findByGateRequestIdOrderByApprovalOrderAsc(gateRequest.getId());
                    boolean hasApprovedApprover = approvers.stream()
                            .anyMatch(a -> a.getApprovalStatus() != null && a.getApprovalStatus().getStatusCode() == 1);

                    if (requestStatusCode != 0 || hasApprovedApprover) {
                        log.warn("[DEBUG] Cannot cancel request - status: {}, hasApprovedApprover: {}",
                                requestStatusCode, hasApprovedApprover);
                        throw new RuntimeException("승인요청 취소는 Submitted 상태에서만 가능합니다.");
                    }

                    CommonGateRequestStatus cancelledStatus = commonGateRequestStatusRepository.findByStatusCode(4)
                            .orElseThrow(
                                    () -> new RuntimeException("Gate request status 'CANCELLED' (code 4) not found"));
                    gateRequest.setRequestStatus(cancelledStatus);
                    gateRequest.setCancelledDate(LocalDateTime.now());
                    gateRequestRepository.save(gateRequest);

                    CommonGateApproverStatus cancelledApproverStatus = commonGateApproverStatusRepository
                            .findByStatusCode(3)
                            .orElseThrow(
                                    () -> new RuntimeException("Gate approver status 'CANCELLED' (code 3) not found"));
                    for (GateApprover approver : approvers) {
                        approver.setApprovalStatus(cancelledApproverStatus);
                        gateApproverRepository.save(approver);
                    }
                    log.info(
                            "[DEBUG] Successfully cancelled gate request (ID: {}) and updated {} approvers to CANCELLED",
                            gateRequest.getId(), approvers.size());
                } else {
                    log.warn("[DEBUG] No SUBMITTED request found for cancellation at level {}", oldGateLevel);
                    throw new RuntimeException("취소할 수 있는 승인요청이 없습니다.");
                }
            }
        }

        // [Performance] 계층 경로 및 Root Folder 업데이트
        updateHierarchyPath(measure);

        measure = measureRepository.save(measure);

        // 변경 이력 저장
        if (!changes.isEmpty()) {
            try {
                auditService.logChanges("node_measures", measureId, changes, "UPDATE", requesterId);
            } catch (Exception e) {
                log.error("[updateMeasure] Failed to save audit log: {}", e.getMessage(), e);
                // Audit 로그 실패는 메인 로직에 영향을 주지 않도록 예외를 무시
            }
        }

        // Return updated details using list service
        return measureListService.getMeasureDetail(measureId);
    }

    /**
     * Root folder 아래 Unclassified 폴더를 찾거나 생성하고, 그 아래에 Unclassified Module을 찾거나 생성한
     * 후 Measure를 생성
     * 
     * @param moduleName Measure 이름 (Module 이름은 항상 "Unclassified"로 생성됨)
     */
    public Long createMeasureWithModule(Long rootFolderId, String moduleName, String moduleDescription,
            String creatorId,
            String moduleLeaderId, String boardCoachId, String pmoId, String controllerId) {

        // 1. Root Folder 검증
        Folder rootFolder = folderRepository.findById(rootFolderId)
                .orElseThrow(() -> new RuntimeException("Root Folder not found: " + rootFolderId));

        if (rootFolder.getParentFolder() != null) {
            throw new RuntimeException("Selected folder is not a Root Folder: " + rootFolderId);
        }

        // 2. Unclassified Folder 찾기 또는 생성
        Folder unclassifiedFolder = folderRepository
                .findByParentFolderIdAndNameAndUseYnTrue(rootFolder.getId(), "Unclassified")
                .orElseGet(() -> {
                    // Root folder 아래에 folder level이 5 이상은 생성 불가
                    int newLevel = rootFolder.getLevel() + 1;
                    if (newLevel > 5) {
                        throw new RuntimeException(
                                "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level " + newLevel + ")");
                    }

                    Folder newFolder = new Folder();
                    newFolder.setName("Unclassified");
                    newFolder.setParentFolder(rootFolder);
                    newFolder.setRootFolder(rootFolder);
                    newFolder.setLevel(newLevel);
                    newFolder.setUseYn(true);
                    newFolder.setRegisteredDate(LocalDateTime.now());
                    newFolder.setModifiedDate(LocalDateTime.now());

                    // Set folder path
                    String parentPath = rootFolder.getFolderPath();
                    if (parentPath == null)
                        parentPath = "/" + rootFolder.getId();
                    // ID가 생성되기 전이라 정확한 path 설정이 어렵지만, save 후 재설정하거나 trigger/logic 필요
                    // 여기서는 일단 save -> ID 생성 -> Path Update 패턴 사용 권장되나
                    // 간단히 save 먼저 수행

                    return folderRepository.save(newFolder);
                });

        // Unclassified Folder Path Fix (If newly created)
        if (unclassifiedFolder.getFolderPath() == null) {
            String parentPath = rootFolder.getFolderPath() != null ? rootFolder.getFolderPath()
                    : "/" + rootFolder.getId();
            unclassifiedFolder.setFolderPath(parentPath + "/" + unclassifiedFolder.getId());
            unclassifiedFolder = folderRepository.save(unclassifiedFolder);
        }

        // unclassifiedFolder를 final 변수로 복사 (lambda 표현식에서 사용하기 위해)
        final Folder finalUnclassifiedFolder = unclassifiedFolder;

        // 3. Unclassified Module 찾기 또는 생성
        Module module = moduleRepository
                .findByFolderIdAndNameAndUseYnTrue(finalUnclassifiedFolder.getId(), "Unclassified")
                .orElseGet(() -> {
                    Module newModule = new Module();
                    newModule.setName("Unclassified");
                    newModule.setDescription("Default module for unclassified measures");
                    newModule.setFolder(finalUnclassifiedFolder);
                    newModule.setUseYn(true);
                    newModule.setRegisteredDate(LocalDateTime.now());
                    newModule.setModifiedDate(LocalDateTime.now());

                    // Module Leader 설정 (선택사항)
                    if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
                        User moduleLeader = userRepository.findByIdWithPermission(moduleLeaderId)
                                .orElse(null);
                        if (moduleLeader != null) {
                            newModule.setModuleLeader(moduleLeader);
                        }
                    }

                    return moduleRepository.save(newModule);
                });

        // 4. Measure 생성
        Measure measure = new Measure();
        measure.setModule(module);
        // Module Leader ID 설정: Module의 Module Leader가 있으면 사용, 없으면 null
        if (module.getModuleLeader() != null) {
            measure.setModuleLeaderId(module.getModuleLeader().getId());
        } else if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
            // Module에 Module Leader가 없지만 파라미터로 전달된 경우, 유효성 검증 후 설정
            User moduleLeader = userRepository.findByIdWithPermission(moduleLeaderId)
                    .orElse(null);
            if (moduleLeader != null) {
                measure.setModuleLeaderId(moduleLeaderId);
            }
            // 유효하지 않은 ID인 경우 null로 유지 (외래 키 제약 조건 위반 방지)
        }
        measure.setName(moduleName); // 입력한 이름 그대로 사용
        measure.setDescription(moduleDescription != null && !moduleDescription.trim().isEmpty()
                ? moduleDescription.trim()
                : "Measure description");
        measure.setUseYn(true);
        measure.setRegisteredDate(LocalDateTime.now());
        measure.setModifiedDate(LocalDateTime.now());

        // Creator 설정
        if (creatorId != null) {
            User creator = userRepository.findByIdWithPermission(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            measure.setCreator(creator);
            // Measure Owner를 Creator로 설정
            measure.setMeasureOwner(creatorId);
        }

        // Gate Level 0 (Start)
        CommonMeasureStatus status0 = commonMeasureStatusRepository.findByStatusCode(0) // IL0
                .orElseThrow(() -> new RuntimeException("Gate Level 0 not found"));
        measure.setGateLevel(status0);

        // Board Coach 설정
        if (boardCoachId != null && !boardCoachId.trim().isEmpty()) {
            measure.setBoardCoachId(boardCoachId);
        }

        // PMO 설정
        if (pmoId != null && !pmoId.trim().isEmpty()) {
            measure.setPmoId(pmoId);
        }

        // Controller 설정
        if (controllerId != null && !controllerId.trim().isEmpty()) {
            measure.setControllerId(controllerId);
        }

        // root_folder_id 및 hierarchy_path 자동 계산 및 설정
        updateHierarchyPath(measure);

        // Measure ID 임시 설정 (저장 후 ID 발급받아 재설정)
        measure.setMeasureId("TEMP-" + System.currentTimeMillis());

        measure = measureRepository.save(measure);

        // ID 발급 후 Measure ID 재설정 (M-000001 형식, 6자리)
        String finalMeasureId = String.format("M-%06d", measure.getId());
        measure.setMeasureId(finalMeasureId);
        measure = measureRepository.save(measure);

        log.info("[createMeasureWithModule] Measure created with id: {}", measure.getId());

        return measure.getId();
    }

    /**
     * 특정 모듈 하위에 다수의 Measure 일괄 생성 (Excel Import)
     */
    public int bulkCreateMeasures(Long moduleId, List<Map<String, Object>> measuresData, String userId) {
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found: " + moduleId));

        User creator = userRepository.findByIdWithPermission(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        CommonMeasureStatus status0 = commonMeasureStatusRepository.findByStatusCode(0) // IL0
                .orElseThrow(() -> new RuntimeException("Gate Level 0 not found"));

        List<Measure> measuresToSave = new ArrayList<>();

        for (Map<String, Object> data : measuresData) {
            String name = (String) data.get("name");
            if (name == null || name.trim().isEmpty()) {
                continue; // Skip invalid data
            }

            Measure measure = new Measure();
            measure.setModule(module);
            measure.setName(name);
            measure.setDescription((String) data.get("description"));
            measure.setCreator(creator);
            measure.setGateLevel(status0);
            measure.setUseYn(true);
            measure.setRegisteredDate(LocalDateTime.now());
            measure.setModifiedDate(LocalDateTime.now());

            // Optional Fields
            if (data.containsKey("measureOwner")) {
                measure.setMeasureOwner((String) data.get("measureOwner"));
            }
            if (data.containsKey("moduleLeader")) {
                measure.setModuleLeaderId((String) data.get("moduleLeader"));
            }
            // Add other fields as needed...

            updateHierarchyPath(measure);
            measuresToSave.add(measure);
        }

        if (!measuresToSave.isEmpty()) {
            measureRepository.saveAll(measuresToSave);
            // Update Measure IDs (M-000001 형식, 6자리)
            for (Measure m : measuresToSave) {
                m.setMeasureId(String.format("M-%06d", m.getId()));
            }
            measureRepository.saveAll(measuresToSave); // Update again with IDs
            log.info("[bulkCreateMeasures] Created {} measures for module {}", measuresToSave.size(), moduleId);
        }

        return measuresToSave.size();
    }

    /**
     * [Performance] Measure의 계층 경로(Hierarchy Path) 및 Root Folder 업데이트
     * path format: /root_folder/../folder/module/workstream/project/initiative
     */
    private void updateHierarchyPath(Measure measure) {
        StringBuilder pathBuilder = new StringBuilder();
        Folder rootFolder = null;

        // 1. Build path from bottom up (Initiative -> Project -> Workstream -> Module)
        // And find the Folder (which is attached to Module)
        Folder folder = null;
        Module module = null;

        // Update logic sets only one parent on the measure, so we check which one is
        // set
        // and traverse up using the entity relationships.
        if (measure.getInitiative() != null) {
            Initiative initiative = measure.getInitiative();
            pathBuilder.insert(0, "/" + initiative.getId());

            if (initiative.getProject() != null) {
                Project project = initiative.getProject();
                pathBuilder.insert(0, "/" + project.getId());
                if (project.getWorkstream() != null) {
                    Workstream workstream = project.getWorkstream();
                    pathBuilder.insert(0, "/" + workstream.getId());
                    if (workstream.getModule() != null) {
                        module = workstream.getModule();
                    }
                }
            } else if (initiative.getWorkstream() != null) {
                Workstream workstream = initiative.getWorkstream();
                pathBuilder.insert(0, "/" + workstream.getId());
                if (workstream.getModule() != null) {
                    module = workstream.getModule();
                }
            }
        } else if (measure.getProject() != null) {
            Project project = measure.getProject();
            pathBuilder.insert(0, "/" + project.getId());
            if (project.getWorkstream() != null) {
                Workstream workstream = project.getWorkstream();
                pathBuilder.insert(0, "/" + workstream.getId());
                if (workstream.getModule() != null) {
                    module = workstream.getModule();
                }
            }
        } else if (measure.getWorkstream() != null) {
            Workstream workstream = measure.getWorkstream();
            pathBuilder.insert(0, "/" + workstream.getId());
            if (workstream.getModule() != null) {
                module = workstream.getModule();
            }
        } else if (measure.getModule() != null) {
            module = measure.getModule();
        }

        if (module != null) {
            pathBuilder.insert(0, "/" + module.getId());
            folder = module.getFolder();
        }

        // 2. If folder found, prepend folder path
        if (folder != null) {
            String folderPath = folder.getFolderPath();
            if (folderPath == null || folderPath.trim().isEmpty()) {
                folderPath = "/" + folder.getId();
            }
            pathBuilder.insert(0, folderPath);

            // Find Root Folder
            if (folder.getRootFolder() != null) {
                rootFolder = folder.getRootFolder();
            } else {
                Folder current = folder;
                while (current.getParentFolder() != null) {
                    current = current.getParentFolder();
                }
                rootFolder = current;
            }

            if (folder.getLevel() != null) {
                measure.setFolderDepth(folder.getLevel());
            }
        } else if (module != null) {
            // Module이 있지만 Folder가 없는 경우 - 새로 생성된 Module일 수 있음
            log.warn("[updateHierarchyPath] Module {} has no folder, using module path only", module.getId());
        }

        if (pathBuilder.length() > 0) {
            measure.setHierarchyPath(pathBuilder.toString());
        }

        if (rootFolder != null) {
            measure.setRootFolder(rootFolder);
        }
    }

    /**
     * Potential 데이터 저장 (Financial Effect)
     */
    public void savePotential(com.lge.winx.old.feature.measure.process.dto.SavePotentialRequest request, String userId) {
        if (request.getMeasureId() == null || request.getYear() == null || request.getPotentials() == null) {
            throw new RuntimeException("Measure ID, Year, and Potentials are required");
        }

        Measure measure = measureRepository.findById(request.getMeasureId())
                .orElseThrow(() -> new RuntimeException("Measure not found: " + request.getMeasureId()));

        User inputUser = userRepository.findByIdWithPermission(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        // 기존 Potential 목록 조회 (useYn = true인 것만)
        List<Potential> existingPotentials = potentialRepository.findByMeasureIdAndYear(measure.getId(), request.getYear());
        
        // 전송된 Potential의 식별자 목록 추출 (potentialAccountId + potentialAccountName 조합)
        Set<String> submittedIdentifiers = request.getPotentials().stream()
                .filter(data -> data.getPotentialAccountId() != null)
                .map(data -> {
                    // ETC인 경우 potentialAccountName도 포함하여 고유 식별
                    if (data.getPotentialAccountName() != null && !data.getPotentialAccountName().trim().isEmpty()) {
                        return data.getPotentialAccountId() + ":" + data.getPotentialAccountName().trim();
                    }
                    return data.getPotentialAccountId().toString();
                })
                .collect(java.util.stream.Collectors.toSet());

        // 전송되지 않은 기존 Potential은 삭제된 것으로 간주하여 logical delete 처리
        for (Potential existingPotential : existingPotentials) {
            String existingIdentifier = existingPotential.getPotentialAccount().getId().toString();
            if (existingPotential.getPotentialAccountName() != null && !existingPotential.getPotentialAccountName().trim().isEmpty()) {
                existingIdentifier = existingPotential.getPotentialAccount().getId() + ":" + existingPotential.getPotentialAccountName().trim();
            }
            
            if (!submittedIdentifiers.contains(existingIdentifier)) {
                log.info("[savePotential] Soft deleting potential: measureId={}, potentialAccountId={}, potentialAccountName={}, year={}, id={}", 
                        measure.getId(), existingPotential.getPotentialAccount().getId(), existingPotential.getPotentialAccountName(), request.getYear(), existingPotential.getId());
                
                // 변경 전 useYn 값 저장
                Boolean oldUseYn = existingPotential.getUseYn();
                potentialRepository.softDeleteById(existingPotential.getId());
                
                // Audit 로그 저장 (Potential DELETE)
                try {
                    auditService.logChange("potentials", existingPotential.getId(), "use_yn",
                            oldUseYn, false, "DELETE", userId);
                } catch (Exception e) {
                    log.error("[savePotential] Failed to save audit log for delete: {}", e.getMessage(), e);
                }
            }
        }

        // 전송된 Potential 저장 또는 업데이트
        for (com.lge.winx.old.feature.measure.process.dto.SavePotentialRequest.PotentialData data : request.getPotentials()) {
            if (data.getPotentialAccountId() == null) {
                continue; // potentialAccountId가 없으면 건너뛰기
            }

            CommonPotentialCategory potentialAccount = commonPotentialCategoryRepository
                    .findById(data.getPotentialAccountId())
                    .orElseThrow(() -> new RuntimeException("Potential Account not found: " + data.getPotentialAccountId()));

            // ETC 카테고리인지 확인
            boolean isEtcCategory = "ETC".equals(potentialAccount.getCategoryCode());
            String potentialAccountName = (isEtcCategory && data.getPotentialAccountName() != null && !data.getPotentialAccountName().trim().isEmpty()) 
                    ? data.getPotentialAccountName().trim() : null;

            // 기존 Potential 찾기 또는 생성
            // ETC인 경우 potentialAccountName도 고려하여 조회
            Optional<Potential> existingPotentialOpt;
            if (isEtcCategory && potentialAccountName != null) {
                existingPotentialOpt = potentialRepository
                        .findByMeasureIdAndPotentialAccountIdAndPotentialAccountNameAndYear(measure.getId(), potentialAccount.getId(), potentialAccountName, request.getYear());
            } else {
                existingPotentialOpt = potentialRepository
                        .findByMeasureIdAndPotentialAccountIdAndYear(measure.getId(), potentialAccount.getId(), request.getYear());
            }
            
            Potential potential;
            boolean isNew = false;
            List<AuditService.ColumnChange> changes = new ArrayList<>();
            
            if (existingPotentialOpt.isPresent()) {
                // 기존 데이터가 있으면 업데이트
                potential = existingPotentialOpt.get();
                
                // 변경 전 값 저장
                Boolean oldUseYn = potential.getUseYn();
                String oldPotentialAccountName = potential.getPotentialAccountName();
                Integer oldYear = potential.getYear();
                
                // 삭제된 Potential을 다시 활성화
                if (potential.getUseYn() != null && !potential.getUseYn()) {
                    potential.setUseYn(true);
                    changes.add(new AuditService.ColumnChange("use_yn", oldUseYn, true));
                    log.debug("[savePotential] Reactivating deleted potential: measureId={}, potentialAccountId={}, year={}, id={}", 
                            measure.getId(), potentialAccount.getId(), request.getYear(), potential.getId());
                }
                log.debug("[savePotential] Updating existing potential: measureId={}, potentialAccountId={}, year={}, id={}", 
                        measure.getId(), potentialAccount.getId(), request.getYear(), potential.getId());
            } else {
                // 기존 데이터가 없으면 새로 생성
                potential = new Potential();
                potential.setMeasure(measure);
                potential.setPotentialAccount(potentialAccount);
                potential.setYear(request.getYear());
                potential.setUseYn(true);
                isNew = true;
                log.debug("[savePotential] Creating new potential: measureId={}, potentialAccountId={}, year={}", 
                        measure.getId(), potentialAccount.getId(), request.getYear());
            }

            // 기존 데이터가 있어도 measure, potentialAccount, year, inputUser는 업데이트 (최신 정보 반영)
            if (!isNew) {
                // 변경 전 값과 비교하여 변경 사항 수집
                if (!java.util.Objects.equals(potential.getYear(), request.getYear())) {
                    changes.add(new AuditService.ColumnChange("year", potential.getYear(), request.getYear()));
                }
            }
            potential.setMeasure(measure);
            potential.setPotentialAccount(potentialAccount);
            potential.setYear(request.getYear());
            potential.setInputUser(inputUser);
            potential.setUseYn(true); // 저장 시 항상 활성화
            
            // ETC 카테고리인 경우 potential_account_name 저장
            String newPotentialAccountName = null;
            if (isEtcCategory) {
                newPotentialAccountName = potentialAccountName;
            }
            if (!isNew && !java.util.Objects.equals(potential.getPotentialAccountName(), newPotentialAccountName)) {
                changes.add(new AuditService.ColumnChange("potential_account_name", potential.getPotentialAccountName(), newPotentialAccountName));
            }
            potential.setPotentialAccountName(newPotentialAccountName);

            // 월별 목표 금액 설정 및 변경 추적
            java.math.BigDecimal[] targetAmounts = {
                data.getTargetAmountJan() != null ? data.getTargetAmountJan() : BigDecimal.ZERO,
                data.getTargetAmountFeb() != null ? data.getTargetAmountFeb() : BigDecimal.ZERO,
                data.getTargetAmountMar() != null ? data.getTargetAmountMar() : BigDecimal.ZERO,
                data.getTargetAmountApr() != null ? data.getTargetAmountApr() : BigDecimal.ZERO,
                data.getTargetAmountMay() != null ? data.getTargetAmountMay() : BigDecimal.ZERO,
                data.getTargetAmountJun() != null ? data.getTargetAmountJun() : BigDecimal.ZERO,
                data.getTargetAmountJul() != null ? data.getTargetAmountJul() : BigDecimal.ZERO,
                data.getTargetAmountAug() != null ? data.getTargetAmountAug() : BigDecimal.ZERO,
                data.getTargetAmountSep() != null ? data.getTargetAmountSep() : BigDecimal.ZERO,
                data.getTargetAmountOct() != null ? data.getTargetAmountOct() : BigDecimal.ZERO,
                data.getTargetAmountNov() != null ? data.getTargetAmountNov() : BigDecimal.ZERO,
                data.getTargetAmountDec() != null ? data.getTargetAmountDec() : BigDecimal.ZERO
            };
            
            String[] monthColumns = {"target_amount_jan", "target_amount_feb", "target_amount_mar", 
                                    "target_amount_apr", "target_amount_may", "target_amount_jun",
                                    "target_amount_jul", "target_amount_aug", "target_amount_sep",
                                    "target_amount_oct", "target_amount_nov", "target_amount_dec"};
            
            java.math.BigDecimal[] oldAmounts = {
                potential.getTargetAmountJan(), potential.getTargetAmountFeb(), potential.getTargetAmountMar(),
                potential.getTargetAmountApr(), potential.getTargetAmountMay(), potential.getTargetAmountJun(),
                potential.getTargetAmountJul(), potential.getTargetAmountAug(), potential.getTargetAmountSep(),
                potential.getTargetAmountOct(), potential.getTargetAmountNov(), potential.getTargetAmountDec()
            };
            
            for (int i = 0; i < 12; i++) {
                // BigDecimal 비교 시 compareTo 사용 (scale 차이 무시)
                if (!isNew && targetAmounts[i].compareTo(oldAmounts[i]) != 0) {
                    changes.add(new AuditService.ColumnChange(monthColumns[i], oldAmounts[i], targetAmounts[i]));
                }
                potential.setTargetAmountByMonth(i + 1, targetAmounts[i]);
            }

            potential = potentialRepository.save(potential);
            
            // Audit 로그 저장
            if (isNew) {
                // INSERT 로그
                try {
                    auditService.logChange("potentials", potential.getId(), "id",
                            null, potential.getId(), "INSERT", userId);
                    auditService.logChange("potentials", potential.getId(), "potential_account_id",
                            null, potentialAccount.getId(), "INSERT", userId);
                    auditService.logChange("potentials", potential.getId(), "year",
                            null, request.getYear(), "INSERT", userId);
                } catch (Exception e) {
                    log.error("[savePotential] Failed to save audit log for insert: {}", e.getMessage(), e);
                }
            } else if (!changes.isEmpty()) {
                // UPDATE 로그
                try {
                    auditService.logChanges("potentials", potential.getId(), changes, "UPDATE", userId);
                } catch (Exception e) {
                    log.error("[savePotential] Failed to save audit log for update: {}", e.getMessage(), e);
                }
            }
        }

        log.info("[savePotential] Saved {} potential records for measure {} and year {}", 
                request.getPotentials().size(), request.getMeasureId(), request.getYear());
    }

    /**
     * Potential 데이터 조회 (Financial Effect)
     */
    public List<com.lge.winx.old.feature.measure.process.dto.PotentialResponseDto> getPotentialsByMeasureIdAndYear(Long measureId, Integer year) {
        if (measureId == null || year == null) {
            throw new RuntimeException("Measure ID and Year are required");
        }

        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        List<Potential> potentials = potentialRepository.findByMeasureIdAndYear(measure.getId(), year);
        
        log.debug("[getPotentialsByMeasureIdAndYear] Found {} potential records for measure {} and year {}", 
                potentials.size(), measureId, year);
        
        // Potential 엔티티를 DTO로 변환
        return potentials.stream().map(p -> {
            com.lge.winx.old.feature.measure.process.dto.PotentialResponseDto dto = new com.lge.winx.old.feature.measure.process.dto.PotentialResponseDto();
            dto.setId(p.getId());
            dto.setPotentialAccountId(p.getPotentialAccount().getId());
            // potential_account_name이 있으면 우선 사용 (ETC 선택 시 사용자 입력값), 없으면 공통코드의 이름 사용
            if (p.getPotentialAccountName() != null && !p.getPotentialAccountName().trim().isEmpty()) {
                dto.setPotentialAccountName(p.getPotentialAccountName());
                dto.setPotentialAccountNameEn(p.getPotentialAccountName()); // ETC는 영문명도 동일하게
            } else {
                dto.setPotentialAccountName(p.getPotentialAccount().getCategoryName());
                dto.setPotentialAccountNameEn(p.getPotentialAccount().getCategoryNameEn());
            }
            dto.setYear(p.getYear());
            dto.setTargetAmountJan(p.getTargetAmountJan());
            dto.setTargetAmountFeb(p.getTargetAmountFeb());
            dto.setTargetAmountMar(p.getTargetAmountMar());
            dto.setTargetAmountApr(p.getTargetAmountApr());
            dto.setTargetAmountMay(p.getTargetAmountMay());
            dto.setTargetAmountJun(p.getTargetAmountJun());
            dto.setTargetAmountJul(p.getTargetAmountJul());
            dto.setTargetAmountAug(p.getTargetAmountAug());
            dto.setTargetAmountSep(p.getTargetAmountSep());
            dto.setTargetAmountOct(p.getTargetAmountOct());
            dto.setTargetAmountNov(p.getTargetAmountNov());
            dto.setTargetAmountDec(p.getTargetAmountDec());
            return dto;
        }).collect(java.util.stream.Collectors.toList());
    }

    /**
     * Task 목록 조회 (Measure ID로) - useYn = true만 조회
     */
    public List<com.lge.winx.old.feature.measure.process.dto.TaskResponseDto> getTasksByMeasureId(Long measureId) {
        if (measureId == null) {
            throw new RuntimeException("Measure ID is required");
        }

        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        List<Task> tasks = taskRepository.findByMeasureIdAndUseYnTrueOrderBySortIndexAsc(measure.getId());
        
        log.debug("[getTasksByMeasureId] Found {} tasks for measure {}", tasks.size(), measureId);
        
        // Task 엔티티를 DTO로 변환
        return tasks.stream().map(task -> {
            com.lge.winx.old.feature.measure.process.dto.TaskResponseDto dto = new com.lge.winx.old.feature.measure.process.dto.TaskResponseDto();
            dto.setId(task.getId());
            dto.setTaskId(task.getTaskId());
            dto.setTaskName(task.getTaskName());
            dto.setDescription(task.getDescription());
            dto.setStatusId(task.getStatusId());
            
            // Status Name 조회
            if (task.getStatusId() != null) {
                commonTaskStatusRepository.findById(task.getStatusId()).ifPresent(status -> {
                    dto.setStatusName(status.getStatusName());
                });
            }
            
            // 날짜 형식 변환 (LocalDate -> String)
            if (task.getPlanStartDate() != null) {
                dto.setPlanStartDate(task.getPlanStartDate().toString());
            }
            if (task.getPlanEndDate() != null) {
                dto.setPlanEndDate(task.getPlanEndDate().toString());
            }
            
            return dto;
        }).collect(java.util.stream.Collectors.toList());
    }

    /**
     * Task 생성
     */
    @Transactional
    public com.lge.winx.old.feature.measure.process.dto.TaskResponseDto createTask(Long measureId,
                                                                                   com.lge.winx.old.feature.measure.process.dto.TaskRequestDto request, String userId) {
        if (measureId == null) {
            throw new RuntimeException("Measure ID is required");
        }

        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        Task task = new Task();
        task.setMeasure(measure);
        // taskId는 자동 생성되므로 null로 설정 (또는 request에서 받은 값이 있으면 사용)
        task.setTaskId(null); // 자동 생성되도록 null로 설정
        task.setTaskName(request.getTaskName());
        task.setDescription(request.getDescription());
        // statusId가 null이면 기본값 1 (Not Started) 설정
        Integer statusIdValue = request.getStatusId() != null ? request.getStatusId() : 1;
        commonTaskStatusRepository.findById(statusIdValue).ifPresent(task::setStatus);
        
        // 날짜 변환 (String -> LocalDate)
        if (request.getPlanStartDate() != null && !request.getPlanStartDate().isEmpty()) {
            task.setPlanStartDate(java.time.LocalDate.parse(request.getPlanStartDate()));
        }
        if (request.getPlanEndDate() != null && !request.getPlanEndDate().isEmpty()) {
            task.setPlanEndDate(java.time.LocalDate.parse(request.getPlanEndDate()));
        }
        
        // sort_index 설정 (현재 최대값 + 1) - useYn = true인 Task만 카운트
        long taskCount = taskRepository.countByMeasureIdAndUseYnTrue(measure.getId());
        task.setSortIndex((int) taskCount + 1);

        task = taskRepository.save(task);
        
        // 저장 후 ID를 받아서 task_id 자동 생성 (T-000001 형식)
        String oldTaskId = task.getTaskId();
        if (task.getTaskId() == null || task.getTaskId().isEmpty()) {
            String generatedTaskId = String.format("T-%06d", task.getId());
            task.setTaskId(generatedTaskId);
            task = taskRepository.save(task); // task_id 업데이트
        }
        
        // Audit 로그 저장 (Task INSERT)
        try {
            auditService.logChange("tasks", task.getId(), "id",
                    null, task.getId(), "INSERT", userId);
            auditService.logChange("tasks", task.getId(), "task_name",
                    null, task.getTaskName(), "INSERT", userId);
            if (oldTaskId == null || oldTaskId.isEmpty()) {
                auditService.logChange("tasks", task.getId(), "task_id",
                        null, task.getTaskId(), "UPDATE", userId);
            }
            auditService.logChange("tasks", task.getId(), "status_id",
                    null, task.getStatusId(), "INSERT", userId);
        } catch (Exception e) {
            log.error("[createTask] Failed to save audit log: {}", e.getMessage(), e);
        }
        
        log.info("[createTask] Created task {} with task_id {} for measure {}", task.getId(), task.getTaskId(), measureId);
        
        // DTO로 변환하여 반환
        return convertTaskToDto(task);
    }

    /**
     * Task 업데이트
     */
    @Transactional
    public com.lge.winx.old.feature.measure.process.dto.TaskResponseDto updateTask(Long measureId, Long taskId,
                                                                                   com.lge.winx.old.feature.measure.process.dto.TaskRequestDto request) {
        if (measureId == null || taskId == null) {
            throw new RuntimeException("Measure ID and Task ID are required");
        }

        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));

        // Task가 해당 Measure에 속하는지 확인
        if (!task.getMeasure().getId().equals(measure.getId())) {
            throw new RuntimeException("Task does not belong to the specified measure");
        }

        // 삭제된 Task인지 확인
        if (task.getUseYn() != null && !task.getUseYn()) {
            throw new RuntimeException("Task is already deleted (use_yn = false): " + taskId);
        }

        // 변경 이력 추적을 위한 변경 전 값 저장
        List<AuditService.ColumnChange> changes = new ArrayList<>();
        String oldTaskId = task.getTaskId();
        String oldTaskName = task.getTaskName();
        String oldDescription = task.getDescription();
        Integer oldStatusId = task.getStatusId();
        java.time.LocalDate oldPlanStartDate = task.getPlanStartDate();
        java.time.LocalDate oldPlanEndDate = task.getPlanEndDate();
        
        // 업데이트
        if (request.getTaskId() != null) {
            String newTaskId = request.getTaskId();
            if (!java.util.Objects.equals(newTaskId, oldTaskId)) {
                changes.add(new AuditService.ColumnChange("task_id", oldTaskId, newTaskId));
                task.setTaskId(newTaskId);
            }
        }
        if (request.getTaskName() != null) {
            String newTaskName = request.getTaskName();
            if (!newTaskName.equals(oldTaskName)) {
                changes.add(new AuditService.ColumnChange("task_name", oldTaskName, newTaskName));
                task.setTaskName(newTaskName);
            }
        }
        if (request.getDescription() != null) {
            String newDescription = request.getDescription();
            if (!java.util.Objects.equals(newDescription, oldDescription)) {
                changes.add(new AuditService.ColumnChange("description", oldDescription, newDescription));
                task.setDescription(newDescription);
            }
        }
        // statusId가 null이 아니면 업데이트, null이면 기본값 1 (Not Started) 설정
        Integer newStatusId;
        if (request.getStatusId() != null) {
            newStatusId = request.getStatusId();
        } else {
            // statusId가 null이면 기본값 1 설정 (Not Started)
            newStatusId = 1;
        }
        if (!java.util.Objects.equals(newStatusId, oldStatusId)) {
            changes.add(new AuditService.ColumnChange("status_id", oldStatusId, newStatusId));
            // Set the status relationship object instead of statusId to persist the value
            commonTaskStatusRepository.findById(newStatusId).ifPresent(task::setStatus);
        }
        if (request.getPlanStartDate() != null && !request.getPlanStartDate().isEmpty()) {
            java.time.LocalDate newPlanStartDate = java.time.LocalDate.parse(request.getPlanStartDate());
            if (!java.util.Objects.equals(newPlanStartDate, oldPlanStartDate)) {
                changes.add(new AuditService.ColumnChange("plan_start_date", oldPlanStartDate, newPlanStartDate));
                task.setPlanStartDate(newPlanStartDate);
            }
        }
        if (request.getPlanEndDate() != null && !request.getPlanEndDate().isEmpty()) {
            java.time.LocalDate newPlanEndDate = java.time.LocalDate.parse(request.getPlanEndDate());
            if (!java.util.Objects.equals(newPlanEndDate, oldPlanEndDate)) {
                changes.add(new AuditService.ColumnChange("plan_end_date", oldPlanEndDate, newPlanEndDate));
                task.setPlanEndDate(newPlanEndDate);
            }
        }

        task = taskRepository.save(task);
        
        // Audit 로그 저장
        String auditUserId = measure.getCreator() != null ? measure.getCreator().getId() : null;
        if (!changes.isEmpty() && auditUserId != null) {
            try {
                auditService.logChanges("tasks", taskId, changes, "UPDATE", auditUserId);
            } catch (Exception e) {
                log.error("[updateTask] Failed to save audit log: {}", e.getMessage(), e);
            }
        }
        
        log.info("[updateTask] Updated task {} for measure {}", taskId, measureId);
        
        return convertTaskToDto(task);
    }

    /**
     * Task 삭제 (여러 개) - Soft Delete
     */
    @Transactional
    public void deleteTasks(Long measureId, List<Long> taskIds) {
        if (measureId == null || taskIds == null || taskIds.isEmpty()) {
            throw new RuntimeException("Measure ID and Task IDs are required");
        }

        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        // Task들이 해당 Measure에 속하는지 확인 (useYn = true인 Task만 확인)
        List<Task> tasks = taskRepository.findAllById(taskIds);
        for (Task task : tasks) {
            if (!task.getMeasure().getId().equals(measure.getId())) {
                throw new RuntimeException("Task " + task.getId() + " does not belong to the specified measure");
            }
            if (task.getUseYn() != null && !task.getUseYn()) {
                log.warn("[deleteTasks] Task already deleted: ID: {}", task.getId());
            }
        }

        // 변경 전 useYn 값 저장
        Map<Long, Boolean> oldUseYnMap = new java.util.HashMap<>();
        for (Task task : tasks) {
            oldUseYnMap.put(task.getId(), task.getUseYn());
        }

        // Soft delete 최적화: 직접 UPDATE 쿼리 사용
        taskRepository.softDeleteByIdIn(taskIds);
        
        // Audit 로그 저장 (Task DELETE)
        String userId = measure.getCreator() != null ? measure.getCreator().getId() : null;
        if (userId != null) {
            for (Long taskId : taskIds) {
                try {
                    Boolean oldUseYn = oldUseYnMap.get(taskId);
                    if (oldUseYn != null) {
                        auditService.logChange("tasks", taskId, "use_yn",
                                oldUseYn, false, "DELETE", userId);
                    }
                } catch (Exception e) {
                    log.error("[deleteTasks] Failed to save audit log for task {}: {}", taskId, e.getMessage(), e);
                }
            }
        }
        
        log.info("[deleteTasks] Soft deleted {} tasks for measure {}", taskIds.size(), measureId);
    }

    /**
     * Potential 삭제 (여러 개) - Soft Delete
     */
    @Transactional
    public void deletePotentials(Long measureId, List<Integer> potentialAccountIds, Integer year) {
        if (measureId == null || potentialAccountIds == null || potentialAccountIds.isEmpty() || year == null) {
            throw new RuntimeException("Measure ID, Potential Account IDs, and Year are required");
        }

        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        // 삭제할 Potential 목록 조회
        List<Long> potentialIdsToDelete = new ArrayList<>();
        Map<Long, Boolean> oldUseYnMap = new java.util.HashMap<>();
        for (Integer potentialAccountId : potentialAccountIds) {
            Optional<Potential> potentialOpt = potentialRepository
                    .findByMeasureIdAndPotentialAccountIdAndYear(measure.getId(), potentialAccountId, year);
            
            if (potentialOpt.isPresent()) {
                Potential potential = potentialOpt.get();
                if (potential.getUseYn() != null && !potential.getUseYn()) {
                    log.warn("[deletePotentials] Potential already deleted: measureId={}, potentialAccountId={}, year={}, id={}", 
                            measure.getId(), potentialAccountId, year, potential.getId());
                } else {
                    potentialIdsToDelete.add(potential.getId());
                    oldUseYnMap.put(potential.getId(), potential.getUseYn());
                }
            } else {
                log.warn("[deletePotentials] Potential not found: measureId={}, potentialAccountId={}, year={}", 
                        measure.getId(), potentialAccountId, year);
            }
        }

        if (!potentialIdsToDelete.isEmpty()) {
            // Soft delete 최적화: 직접 UPDATE 쿼리 사용
            potentialRepository.softDeleteByIdIn(potentialIdsToDelete);
            
            // Audit 로그 저장 (Potential DELETE)
            String userId = measure.getCreator() != null ? measure.getCreator().getId() : null;
            if (userId != null) {
                for (Long potentialId : potentialIdsToDelete) {
                    try {
                        Boolean oldUseYn = oldUseYnMap.get(potentialId);
                        if (oldUseYn != null) {
                            auditService.logChange("potentials", potentialId, "use_yn",
                                    oldUseYn, false, "DELETE", userId);
                        }
                    } catch (Exception e) {
                        log.error("[deletePotentials] Failed to save audit log for potential {}: {}", potentialId, e.getMessage(), e);
                    }
                }
            }
            
            log.info("[deletePotentials] Soft deleted {} potentials for measure {}, year {}", 
                    potentialIdsToDelete.size(), measureId, year);
        }
    }

    /**
     * Task 엔티티를 DTO로 변환
     */
    private com.lge.winx.old.feature.measure.process.dto.TaskResponseDto convertTaskToDto(Task task) {
        com.lge.winx.old.feature.measure.process.dto.TaskResponseDto dto = new com.lge.winx.old.feature.measure.process.dto.TaskResponseDto();
        dto.setId(task.getId());
        dto.setTaskId(task.getTaskId());
        dto.setTaskName(task.getTaskName());
        dto.setDescription(task.getDescription());
        dto.setStatusId(task.getStatusId());
        
        // Status Name 조회
        if (task.getStatusId() != null) {
            commonTaskStatusRepository.findById(task.getStatusId()).ifPresent(status -> {
                dto.setStatusName(status.getStatusName());
            });
        }
        
        // 날짜 형식 변환
        if (task.getPlanStartDate() != null) {
            dto.setPlanStartDate(task.getPlanStartDate().toString());
        }
        if (task.getPlanEndDate() != null) {
            dto.setPlanEndDate(task.getPlanEndDate().toString());
        }
        
        return dto;
    }
}
