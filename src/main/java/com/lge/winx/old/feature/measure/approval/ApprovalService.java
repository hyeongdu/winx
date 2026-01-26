package com.lge.winx.old.feature.measure.approval;

import com.lge.winx.old.domain.common.CommonGateApproverStatus;
import com.lge.winx.old.domain.common.CommonGateRequestStatus;
import com.lge.winx.old.domain.common.CommonMeasureStatus;
import com.lge.winx.old.domain.common.CommonUserPermission;
import com.lge.winx.old.domain.measure.GateApprover;
import com.lge.winx.old.domain.measure.GateRequest;
import com.lge.winx.old.domain.measure.Measure;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.measure.approval.dto.ApprovalDto;
import com.lge.winx.old.feature.measure.approval.dto.ApprovalHistoryDto;
import com.lge.winx.old.feature.measure.approval.dto.MyApprovalsDto;

import com.lge.winx.old.feature.measure.common.repository.MeasureRepository;
import com.lge.winx.old.feature.measure.process.repository.GateRequestRepository;
import com.lge.winx.old.feature.measure.process.repository.GateApproverRepository;
import com.lge.winx.old.feature.user.UserRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonGateApproverStatusRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonGateRequestStatusRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonMeasureStatusRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonUserPermissionRepository;
import com.lge.winx.old.feature.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ApprovalService {

    private final MeasureRepository measureRepository;

    private final GateRequestRepository gateRequestRepository;

    private final GateApproverRepository gateApproverRepository;

    private final CommonGateRequestStatusRepository commonGateRequestStatusRepository;

    private final CommonGateApproverStatusRepository commonGateApproverStatusRepository;

    private final CommonUserPermissionRepository commonUserPermissionRepository;

    private final CommonMeasureStatusRepository commonMeasureStatusRepository;

    private final UserRepository userRepository;

    private final AuditService auditService;

    // Injecting MeasureService might cause a cycle if not careful.
    // Usually approval service needs MeasureService to get measure details.
    // But here we might just need repository access.
    // Ideally we should avoid circular dependencies.

    /**
     * 내가 승인요청한 Measure 목록 조회
     */
    public List<MyApprovalsDto> getMyApprovals(String userId, String permissionCode) {
        return getMyApprovalsPage(userId, permissionCode, null, null, null, null, null,
                PageRequest.of(0, Integer.MAX_VALUE)).getContent();
    }

    /**
     * 내가 승인요청한 Measure 목록 조회 (페이징 지원)
     */
    public Page<MyApprovalsDto> getMyApprovalsPage(String userId, String permissionCode, Long folderId,
            String statusFilter, String startDate, String endDate, String searchText, Pageable pageable) {
        log.info(
                "[DEBUG] getMyApprovalsPage called - UserId: {}, Permission: {}, Folder: {}, StatusFilter: {}, StartDate: {}, EndDate: {}, SearchText: {}",
                userId, permissionCode, folderId, statusFilter, startDate, endDate, searchText);

        // PMO 또는 ADMIN 권한 확인
        boolean isPmoOrAdmin = permissionCode != null && ("PMO".equalsIgnoreCase(permissionCode) ||
                "ADM".equalsIgnoreCase(permissionCode) ||
                "ADMIN".equalsIgnoreCase(permissionCode));

        // MEASURE_OWNER 권한 확인
        boolean isMeasureOwner = permissionCode != null && ("MEASURE_OWNER".equalsIgnoreCase(permissionCode) ||
                "0".equals(permissionCode));

        // 날짜 파라미터 파싱 (YYYY-MM-DD 형식)
        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        try {
            if (startDate != null && !startDate.trim().isEmpty()) {
                // HTML5 date input은 "YYYY-MM-DD" 형식
                startDateTime = java.time.LocalDate.parse(startDate).atStartOfDay();
            }
            if (endDate != null && !endDate.trim().isEmpty()) {
                // 종료일은 해당 날짜의 23:59:59까지 포함
                endDateTime = java.time.LocalDate.parse(endDate).atTime(23, 59, 59);
            }
        } catch (Exception e) {
            log.warn("[getMyApprovalsPage] 날짜 파싱 실패: startDate={}, endDate={}, error={}",
                    startDate, endDate, e.getMessage());
        }

        // [Performance Optimization] Window Function을 사용한 완벽한 DB Pagination
        // 기존: Key 조회 -> 인메모리 그룹핑 -> 페이징 -> Detail 조회 (메모리 이슈 가능성)
        // 변경: Native Query로 DB에서 그룹핑 및 순위 산정 -> 페이징된 ID만 조회 -> Detail 조회

        // Native Query에서 'registeredDate'(Property) 대신 'registered_date'(Column)을 사용해야
        // 함
        // Pageable 객체를 재생성하여 Sort 필드명을 DB 컬럼명으로 매핑
        org.springframework.data.domain.Sort dbSort = org.springframework.data.domain.Sort
                .by(org.springframework.data.domain.Sort.Direction.DESC, "registered_date");
        Pageable dbPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), dbSort);

        Page<Long> pagedIds = gateRequestRepository.findFilteredIdsWithRowNumber(
                userId, isPmoOrAdmin, isMeasureOwner, folderId, statusFilter, startDateTime, endDateTime, searchText,
                dbPageable);

        if (pagedIds.isEmpty()) {
            return Page.empty(pageable);
        }

        // 페이징된 ID로 실제 데이터 조회 (Fetch Join 사용)
        List<GateRequest> pagedRequests = gateRequestRepository.findByIdsWithDetails(pagedIds.getContent());

        // DTO 변환
        List<MyApprovalsDto> result = new ArrayList<>();
        // ID 순서 유지를 위해 Map 사용
        Map<Long, GateRequest> requestMap = pagedRequests.stream()
                .collect(Collectors.toMap(GateRequest::getId, gr -> gr));

        for (Long id : pagedIds.getContent()) {
            GateRequest gr = requestMap.get(id);
            if (gr != null) {
                result.add(convertToMyApprovalsDto(gr, userId, isPmoOrAdmin, isMeasureOwner));
            }
        }

        log.info("[getMyApprovalsPage] 조회된 ID 개수: {}, 변환된 DTO 개수: {}", pagedIds.getContent().size(), result.size());

        return new org.springframework.data.domain.PageImpl<>(result, pageable, pagedIds.getTotalElements());
    }

    // Helper to convert GateRequest to MyApprovalsDto
    private MyApprovalsDto convertToMyApprovalsDto(GateRequest gr, String userId, boolean isPmoOrAdmin,
            boolean isMeasureOwner) {
        // ... (Full DTO conversion logic from MeasureService.java) ...
        // Note: Copying the massive block from MeasureService.java
        // Since I cannot call `measureService` logic here easily without circular dep,
        // I will rely on logic being entirely self-contained in this method using the
        // passed entities.

        Measure measure = gr.getMeasure();
        MyApprovalsDto dto = new MyApprovalsDto();
        dto.setId(measure.getId());
        dto.setMeasureId(measure.getMeasureId());
        dto.setName(measure.getName());
        dto.setGateRequestId(gr.getId());

        if (measure.getCreator() != null)
            dto.setCreatorId(measure.getCreator().getId());
        if (gr.getRequester() != null) {
            dto.setRequesterId(gr.getRequester().getId());
            dto.setRequesterName(gr.getRequester().getName());
        }

        if (measure.getGateLevel() != null) {
            dto.setGateLevel(measure.getGateLevel().getStatusCode());
            dto.setLevelupActionName(measure.getGateLevel().getLevelupActionName());
            dto.setGateLevelName(measure.getGateLevel().getGateLevelName());
        }

        dto.setPmo(measure.getPmoId());
        dto.setController(measure.getControllerId());

        if (gr.getRequestStatus() != null) {
            dto.setRequestStatusCode(gr.getRequestStatus().getStatusCode());
            dto.setRequestStatusName(gr.getRequestStatus().getStatusName());
        }

        // Gate Codes
        if (gr.getFromGateCode() != null) {
            dto.setFromGateCode(gr.getFromGateCode());
            commonMeasureStatusRepository.findById(gr.getFromGateCode())
                    .ifPresent(s -> dto.setFromGateLevelName(s.getGateLevelName()));
        }
        if (gr.getToGateCode() != null) {
            dto.setToGateCode(gr.getToGateCode());
            commonMeasureStatusRepository.findById(gr.getToGateCode())
                    .ifPresent(s -> dto.setToGateLevelName(s.getGateLevelName()));
        }

        // Approver Determination Logic
        List<GateApprover> approvers = gr.getGateApprovers();
        GateApprover targetApprover = null;

        // Logic to find targetApprover (Pending)
        if (approvers != null) {
            // Filter nulls and sort
            List<GateApprover> sortedApprovers = approvers.stream()
                    .filter(ga -> ga.getApprover() != null)
                    .sorted(Comparator.comparing(a -> a.getApprovalOrder() != null ? a.getApprovalOrder() : 0))
                    .collect(Collectors.toList());

            // Set 1차, 2차, 3차 승인자 정보
            for (int i = 0; i < sortedApprovers.size() && i < 3; i++) {
                GateApprover ga = sortedApprovers.get(i);
                if (ga.getApprover() != null) {
                    Integer statusCode = ga.getApprovalStatus() != null ? ga.getApprovalStatus().getStatusCode() : null;
                    if (i == 0) {
                        dto.setFirstApproverId(ga.getApprover().getId());
                        dto.setFirstApproverName(ga.getApprover().getName());
                        dto.setFirstApproverStatusCode(statusCode);
                    } else if (i == 1) {
                        dto.setSecondApproverId(ga.getApprover().getId());
                        dto.setSecondApproverName(ga.getApprover().getName());
                        dto.setSecondApproverStatusCode(statusCode);
                    } else if (i == 2) {
                        dto.setThirdApproverId(ga.getApprover().getId());
                        dto.setThirdApproverName(ga.getApprover().getName());
                        dto.setThirdApproverStatusCode(statusCode);
                    }
                }
            }

            for (GateApprover ga : sortedApprovers) {
                if (ga.getApprovalStatus() != null && ga.getApprovalStatus().getStatusCode() == 0) {
                    targetApprover = ga;
                    break;
                }
            }

            // Fallback to first if no pending found (e.g. all approved)
            if (targetApprover == null && !sortedApprovers.isEmpty()) {
                targetApprover = sortedApprovers.get(0);
            }
        }

        if (targetApprover != null && targetApprover.getApprover() != null) {
            dto.setApproverId(targetApprover.getApprover().getId());
            dto.setApproverName(targetApprover.getApprover().getName());
        } else if (gr.getRequester() != null) {
            // Fallback
            dto.setApproverId(gr.getRequester().getId());
            dto.setApproverName(gr.getRequester().getName());
        }

        // Approval Status Logic
        // Find current user's approval status in this gate request
        if (approvers != null && userId != null) {
            for (GateApprover ga : approvers) {
                if (ga.getApprover() != null && userId.equals(ga.getApprover().getId())) {
                    // Found current user's approval record
                    if (ga.getApprovalStatus() != null) {
                        dto.setMyApprovalStatusCode(ga.getApprovalStatus().getStatusCode());
                        dto.setMyApprovalStatusName(ga.getApprovalStatus().getStatusName());
                    }
                    break;
                }
            }
        }

        // Set general approval status (for display in "승인상태" column)
        // Use the target approver's status, or fallback to the first approver's status
        if (targetApprover != null && targetApprover.getApprovalStatus() != null) {
            dto.setApprovalStatusCode(targetApprover.getApprovalStatus().getStatusCode());
            dto.setApprovalStatusName(targetApprover.getApprovalStatus().getStatusName());
        } else if (approvers != null && !approvers.isEmpty()) {
            // Fallback to first approver's status
            GateApprover firstApprover = approvers.get(0);
            if (firstApprover.getApprovalStatus() != null) {
                dto.setApprovalStatusCode(firstApprover.getApprovalStatus().getStatusCode());
                dto.setApprovalStatusName(firstApprover.getApprovalStatus().getStatusName());
            }
        }

        // Set request date and approval date
        dto.setRequestDate(gr.getRegisteredDate());
        if (gr.getApprovedDate() != null) {
            dto.setApprovalDate(gr.getApprovedDate());
        } else if (gr.getRejectedDate() != null) {
            dto.setApprovalDate(gr.getRejectedDate());
        }

        // Set comment
        if (gr.getComment() != null) {
            dto.setComment(gr.getComment());
        }

        return dto;
    }

    /**
     * Measure의 승인 이력 조회 (계층 구조)
     * gate_requests 정보 하위에 gate_approvers 정보를 포함하여 반환
     */
    public List<ApprovalHistoryDto> getApprovalHistory(Long measureId) {
        // Measure ID와 승인요청 단계(from_gate_code -> to_gate_code)와 일치하는 정보를 DB에서 읽는다
        // gateApprovers를 함께 로드하기 위해 JOIN FETCH 사용
        List<GateRequest> gateRequests = gateRequestRepository
                .findByMeasureIdWithApproversOrderByRegisteredDateDesc(measureId);
        List<ApprovalHistoryDto> result = new ArrayList<>();

        for (GateRequest gateRequest : gateRequests) {
            ApprovalHistoryDto historyDto = new ApprovalHistoryDto();

            // GateRequest 정보 설정
            historyDto.setId(gateRequest.getId());
            historyDto.setMeasureId(measureId);
            historyDto.setApprovalStage(getApprovalStage(gateRequest.getFromGateCode(), gateRequest.getToGateCode()));

            Integer requestRound = gateRequest.getRequestRound();
            if (requestRound == null) {
                log.error(
                        "[getApprovalHistory] ERROR: GateRequest ID {} has null requestRound! measureId: {}, fromGateCode: {}, toGateCode: {}",
                        gateRequest.getId(), measureId, gateRequest.getFromGateCode(), gateRequest.getToGateCode());
            }
            historyDto.setRequestRound(requestRound);
            log.info("[getApprovalHistory] GateRequest ID: {}, RequestRound: {}", gateRequest.getId(), requestRound);

            if (gateRequest.getRequester() != null) {
                historyDto.setRequesterId(gateRequest.getRequester().getId());
                historyDto.setRequesterName(gateRequest.getRequester().getName());
            }
            if (gateRequest.getSubmittedDate() != null) {
                historyDto.setApprovalDate(gateRequest.getSubmittedDate());
            }
            if (gateRequest.getRequestStatus() != null) {
                historyDto.setRequestStatusCode(gateRequest.getRequestStatus().getStatusCode());
                historyDto.setRequestStatusName(gateRequest.getRequestStatus().getStatusName());
            }
            historyDto.setComment(gateRequest.getComment());

            // GateApprovers 정보 조회 및 설정
            // 이 DB의 id와 일치하는 gate_approvers 테이블의 record를 읽어온다
            List<GateApprover> approvers = gateRequest.getGateApprovers();
            log.info("[getApprovalHistory] GateRequest ID: {}, approvers size: {}", gateRequest.getId(),
                    approvers != null ? approvers.size() : 0);

            if (approvers != null && !approvers.isEmpty()) {
                historyDto.setTotalApprovers(approvers.size());
                long approvedCount = approvers.stream()
                        .filter(a -> a.getApprovalStatus() != null && a.getApprovalStatus().getStatusCode() == 1)
                        .count();
                historyDto.setApprovedCount((int) approvedCount);

                // gate_approvers 테이블의 record 정보를 담는 JSON 형식으로 전달
                approvers.sort(Comparator.comparing(a -> a.getApprovalOrder() != null ? a.getApprovalOrder() : 0));
                for (GateApprover approver : approvers) {
                    ApprovalDto appDto = new ApprovalDto();
                    appDto.setId(approver.getId());
                    appDto.setMeasureId(measureId);
                    appDto.setApprovalStage(historyDto.getApprovalStage());
                    appDto.setApprovalStep(approver.getApprovalOrder());
                    appDto.setRequestRound(requestRound);

                    if (approver.getApprover() != null) {
                        appDto.setApproverId(approver.getApprover().getId());
                        appDto.setApproverName(approver.getApprover().getName());
                    }
                    appDto.setApprovalDate(approver.getApprovedDate() != null ? approver.getApprovedDate()
                            : (approver.getRejectedDate() != null ? approver.getRejectedDate() : null));

                    if (approver.getApprovalStatus() != null) {
                        appDto.setStatusCode(approver.getApprovalStatus().getStatusCode());
                        appDto.setStatusName(approver.getApprovalStatus().getStatusName());
                    }
                    // Include request status info for frontend button logic
                    if (gateRequest.getRequestStatus() != null) {
                        appDto.setRequestStatusCode(gateRequest.getRequestStatus().getStatusCode());
                        appDto.setRequestStatusName(gateRequest.getRequestStatus().getStatusName());
                    }
                    appDto.setComment(approver.getComment());

                    // GateRequest 하위에 GateApprover 정보 추가
                    historyDto.getApprovers().add(appDto);
                }
                log.info("[getApprovalHistory] GateRequest ID: {}, added {} approvers to historyDto",
                        gateRequest.getId(), historyDto.getApprovers().size());
            } else {
                historyDto.setTotalApprovers(0);
                historyDto.setApprovedCount(0);
                log.warn("[getApprovalHistory] GateRequest ID: {} has no approvers", gateRequest.getId());
            }

            result.add(historyDto);
        }

        return result;
    }

    private String getApprovalStage(Integer fromGateCode, Integer toGateCode) {
        if (fromGateCode == 0 && toGateCode == 1)
            return "IL0->IL1";
        if (fromGateCode == 1 && toGateCode == 2)
            return "IL1->IL2";
        if (fromGateCode == 2 && toGateCode == 3)
            return "IL2->IL3";
        if (fromGateCode == 3 && toGateCode == 4)
            return "IL3->IL4";
        return null;
    }

    private Integer[] getGateCodesFromApprovalStage(String approvalStage) {
        if (approvalStage == null) {
            return null;
        }
        if ("IL0->IL1".equals(approvalStage)) {
            return new Integer[] { 0, 1 };
        } else if ("IL1->IL2".equals(approvalStage)) {
            return new Integer[] { 1, 2 };
        } else if ("IL2->IL3".equals(approvalStage)) {
            return new Integer[] { 2, 3 };
        } else if ("IL3->IL4".equals(approvalStage)) {
            return new Integer[] { 3, 4 };
        }
        return null;
    }

    /**
     * 승인 이력 저장 (GateRequest와 GateApprover 생성)
     */
    @Transactional
    public GateRequest saveApprovalHistory(Measure measure, Integer fromGateCode, Integer toGateCode,
            String requesterId, String comment) {
        // ... (Original Logic) ...
        // Will need to copy logic from MeasureService.saveApprovalHistory
        // But need to ensure it's Public now so MeasureService can call it.

        User requester = userRepository.findByIdWithPermission(requesterId)
                .orElseThrow(() -> new RuntimeException("Requester not found: " + requesterId));

        Optional<GateRequest> existingRequest = gateRequestRepository
                .findTopByMeasureIdAndFromGateCodeAndToGateCodeOrderByRegisteredDateDesc(
                        measure.getId(), fromGateCode, toGateCode);

        Integer requestRound = 1;

        if (existingRequest.isPresent()) {
            GateRequest existing = existingRequest.get();
            if (existing.getRequestStatus() != null) {
                int statusCode = existing.getRequestStatus().getStatusCode();
                if (statusCode == 0 || statusCode == 1) { // SUBMITTED or IN_PROGRESS
                    return existing;
                } else if (statusCode == 3) { // REJECTED
                    requestRound = existing.getRequestRound() + 1;
                } else {
                    // APPROVED or CANCELLED - find max round
                    List<GateRequest> allRequests = gateRequestRepository
                            .findByMeasureIdAndFromGateCodeAndToGateCode(
                                    measure.getId(), fromGateCode, toGateCode);
                    int maxRound = allRequests.stream().mapToInt(GateRequest::getRequestRound).max().orElse(0);
                    requestRound = maxRound + 1;
                }
            }
        }

        CommonGateRequestStatus submittedStatus = commonGateRequestStatusRepository.findByStatusCode(0)
                .orElseThrow(() -> new RuntimeException("Gate request status 'SUBMITTED' (code 0) not found"));

        if (measure == null || measure.getId() == null) {
            throw new RuntimeException("Cannot create GateRequest: Measure is null or not saved yet.");
        }

        GateRequest gateRequest = new GateRequest();
        gateRequest.setMeasure(measure);
        gateRequest.setFromGateCode(fromGateCode);
        gateRequest.setToGateCode(toGateCode);
        gateRequest.setRequestRound(requestRound);
        gateRequest.setRequestStatus(submittedStatus);
        gateRequest.setRequester(requester);
        gateRequest.setSubmittedDate(LocalDateTime.now());
        if (comment != null && !comment.trim().isEmpty()) {
            gateRequest.setComment(comment.trim());
        }
        gateRequest = gateRequestRepository.save(gateRequest);
        
        // Audit 로그 저장 (GateRequest INSERT)
        try {
            auditService.logChange("gate_requests", gateRequest.getId(), "id",
                    null, gateRequest.getId(), "INSERT", requesterId);
            auditService.logChange("gate_requests", gateRequest.getId(), "request_status_code",
                    null, submittedStatus.getStatusCode(), "INSERT", requesterId);
            auditService.logChange("gate_requests", gateRequest.getId(), "from_gate_code",
                    null, fromGateCode, "INSERT", requesterId);
            auditService.logChange("gate_requests", gateRequest.getId(), "to_gate_code",
                    null, toGateCode, "INSERT", requesterId);
        } catch (Exception e) {
            log.error("[saveApprovalHistory] Failed to save audit log for gate_request: {}", e.getMessage(), e);
        }

        CommonGateApproverStatus pendingStatus = commonGateApproverStatusRepository.findByStatusCode(0)
                .orElseThrow(() -> new RuntimeException("Gate approver status 'PENDING' (code 0) not found"));

        if (fromGateCode == 0 && toGateCode == 1) {
            createGateApprover(gateRequest, "PMO", measure.getPmoId(), 1, pendingStatus, requesterId);
        } else if (fromGateCode == 1 && toGateCode == 2) {
            createGateApprover(gateRequest, "CONTROLLER", measure.getControllerId(), 1, pendingStatus, requesterId);
            createGateApprover(gateRequest, "MODULE_LEADER", measure.getModuleLeaderId(), 2, pendingStatus, requesterId);
            createGateApprover(gateRequest, "PMO", measure.getPmoId(), 3, pendingStatus, requesterId);
        } else if (fromGateCode == 2 && toGateCode == 3) {
            createGateApprover(gateRequest, "CONTROLLER", measure.getControllerId(), 1, pendingStatus, requesterId);
            createGateApprover(gateRequest, "MODULE_LEADER", measure.getModuleLeaderId(), 2, pendingStatus, requesterId);
        } else if (fromGateCode == 3 && toGateCode == 4) {
            createGateApprover(gateRequest, "CONTROLLER", measure.getControllerId(), 1, pendingStatus, requesterId);
            createGateApprover(gateRequest, "MODULE_LEADER", measure.getModuleLeaderId(), 2, pendingStatus, requesterId);
        }

        return gateRequest;
    }

    private void createGateApprover(GateRequest gateRequest, String typeCode, String approverId, int order,
            CommonGateApproverStatus status, String requesterId) {
        if (approverId == null || approverId.trim().isEmpty()) {
            log.warn("Approver ID missing for type {} in approval of measure {}", typeCode,
                    gateRequest.getMeasure().getId());
            return;
        }

        CommonUserPermission approverType = commonUserPermissionRepository.findByPermissionName(typeCode)
                .orElseThrow(() -> new RuntimeException("Approver type '" + typeCode + "' not found"));

        User approver = userRepository.findByIdWithPermission(approverId)
                .orElseThrow(() -> new RuntimeException("Approver not found: " + approverId));

        GateApprover gateApprover = new GateApprover();
        gateApprover.setGateRequest(gateRequest);
        gateApprover.setApprover(approver);
        gateApprover.setApproverType(approverType);
        gateApprover.setApprovalStatus(status);
        gateApprover.setApprovalOrder(order);
        gateApprover.setRequestedDate(LocalDateTime.now());
        gateApproverRepository.save(gateApprover);
        
        // Audit 로그 저장 (GateApprover INSERT)
        try {
            auditService.logChange("gate_approvers", gateApprover.getId(), "id",
                    null, gateApprover.getId(), "INSERT", requesterId);
            auditService.logChange("gate_approvers", gateApprover.getId(), "approval_status_code",
                    null, status.getStatusCode(), "INSERT", requesterId);
            auditService.logChange("gate_approvers", gateApprover.getId(), "approval_order",
                    null, order, "INSERT", requesterId);
        } catch (Exception e) {
            log.error("[createGateApprover] Failed to save audit log: {}", e.getMessage(), e);
        }
    }

    // approveMeasure and rejectMeasure need to be implemented here too or moved.
    @Transactional
    public Long approveMeasure(Long measureId, String approverId, String comment) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        // [Modified] Check if user has ADMIN/PMO privileges first
        User approverUser = userRepository.findByIdWithPermission(approverId)
                .orElseThrow(() -> new RuntimeException("User not found: " + approverId));

        // [DEBUG] Log user permission details
        log.info("[approveMeasure] User loaded: {}, Permission object: {}, PermissionName: {}",
                approverId,
                approverUser.getPermission() != null ? "exists" : "NULL",
                approverUser.getPermission() != null ? approverUser.getPermission().getPermissionName() : "NULL");

        boolean hasPrivilege = approverUser.getPermission() != null &&
                ("ADM".equals(approverUser.getPermission().getPermissionName()) ||
                        "PMO".equals(approverUser.getPermission().getPermissionName()));

        log.info("[approveMeasure] User {} hasPrivilege: {}", approverId, hasPrivilege);

        // Find the pending request
        List<GateRequest> allRequests = gateRequestRepository.findByMeasureIdOrderByRegisteredDateDesc(measureId);
        Optional<GateRequest> targetRequestOpt;

        // [DEBUG] Log all requests for this measure
        log.info("[approveMeasure] Found {} total requests for measureId: {}", allRequests.size(), measureId);
        for (GateRequest req : allRequests) {
            log.info("[approveMeasure] Request ID: {}, Status: {} ({}), From: {}, To: {}, Round: {}",
                    req.getId(),
                    req.getRequestStatus() != null ? req.getRequestStatus().getStatusCode() : "null",
                    req.getRequestStatus() != null ? req.getRequestStatus().getStatusName() : "null",
                    req.getFromGateCode(),
                    req.getToGateCode(),
                    req.getRequestRound());
        }

        if (hasPrivilege) {
            // ADMIN/PMO users can approve any pending request, even if they are not
            // registered as approvers
            log.info("[approveMeasure] User {} has ADMIN/PMO privilege. Finding any pending request.", approverId);
            targetRequestOpt = allRequests.stream()
                    .filter(r -> r.getRequestStatus() != null
                            && (r.getRequestStatus().getStatusCode() == 0 || r.getRequestStatus().getStatusCode() == 1)) // SUBMITTED
                                                                                                                         // or
                                                                                                                         // IN_PROGRESS
                    .findFirst();
            log.info("[approveMeasure] After filtering for pending status (0 or 1): found = {}",
                    targetRequestOpt.isPresent());
        } else {
            // Regular users must be registered as approvers
            targetRequestOpt = allRequests.stream()
                    .filter(r -> r.getRequestStatus() != null
                            && (r.getRequestStatus().getStatusCode() == 0 || r.getRequestStatus().getStatusCode() == 1)) // SUBMITTED
                                                                                                                         // or
                                                                                                                         // IN_PROGRESS
                    .filter(r -> {
                        List<GateApprover> approvers = gateApproverRepository
                                .findByGateRequestIdOrderByApprovalOrderAsc(r.getId());
                        return approvers.stream()
                                .anyMatch(ga -> ga.getApprover() != null && ga.getApprover().getId().equals(approverId)
                                        && ga.getApprovalStatus() != null
                                        && ga.getApprovalStatus().getStatusCode() == 0);
                    })
                    .findFirst();
            log.info("[approveMeasure] After filtering for regular user {}: found = {}", approverId,
                    targetRequestOpt.isPresent());
        }

        if (targetRequestOpt.isEmpty()) {
            // [Auto-recovery] If no request exists, but the user is the valid PRIMARY
            // approver for the current stage, create a request.
            // This handles legacy/orphan data where 'My Open Approvals' shows the measure
            // but no GateRequest exists.

            Integer currentGateLevel = measure.getGateLevel() != null ? measure.getGateLevel().getStatusCode() : 0;
            String expectedApprover = null;

            // Determine who can initiate/approve the first step of the transition
            if (currentGateLevel == 0) { // GATE0 -> GATE1
                expectedApprover = measure.getPmoId();
            } else { // GATE1 -> GATE2, GATE2 -> GATE3, etc.
                expectedApprover = measure.getControllerId();
            }

            if ((hasPrivilege || (expectedApprover != null && expectedApprover.equals(approverId)))) {
                log.info(
                        "[approveMeasure] No pending request found, but user {} is authorized to approve for level {}. Creating request automatically.",
                        approverId, currentGateLevel);

                Integer nextGateLevel = getNextStatusCode(currentGateLevel);
                if (nextGateLevel != null) {
                    String requesterId = measure.getCreator() != null ? measure.getCreator().getId() : approverId;
                    // Create new request
                    GateRequest newRequest = saveApprovalHistory(measure, currentGateLevel, nextGateLevel, requesterId,
                            "Auto-generated request during approval");

                    // Use this new request
                    targetRequestOpt = Optional.of(newRequest);
                }
            }
        }

        if (targetRequestOpt.isEmpty()) {
            // Fallback: Try finding by current step transition if user not found in
            // approvers (e.g. admin force approve?)
            // But for now, fail with details
            log.error("[approveMeasure] No pending request found for measureId: {} and approver: {}", measureId,
                    approverId);
            throw new RuntimeException("No pending approval request found for you on this measure.");
        }

        GateRequest gateRequest = targetRequestOpt.get();

        // Validate Gate Request Status (Double check)
        if (gateRequest.getRequestStatus().getStatusCode() == 2) { // APPROVED
            throw new RuntimeException("Request already approved.");
        }
        if (gateRequest.getRequestStatus().getStatusCode() >= 3) { // REJECTED/CANCELLED
            throw new RuntimeException("Request is rejected or cancelled.");
        }

        // Find all approvers ordered
        List<GateApprover> approvers = gateApproverRepository
                .findByGateRequestIdOrderByApprovalOrderAsc(gateRequest.getId());

        // Find the first pending approver
        GateApprover currentApprover = null;
        for (GateApprover ga : approvers) {
            if (ga.getApprovalStatus().getStatusCode() == 0) { // PENDING
                currentApprover = ga;
                break;
            }
        }

        if (currentApprover == null) {
            return measureId;
        }

        // [Modified] For ADMIN/PMO users who are not registered as approvers,
        // approve on behalf of the current pending approver
        if (hasPrivilege && !currentApprover.getApprover().getId().equals(approverId)) {
            log.info("[approveMeasure] ADMIN/PMO user {} approving on behalf of {}",
                    approverId, currentApprover.getApprover().getName());
            // Update the approver to the actual user
            currentApprover.setApprover(approverUser);
        } else if (!hasPrivilege && !currentApprover.getApprover().getId().equals(approverId)) {
            // Regular users must be the designated approver
            throw new RuntimeException(
                    "It is not your turn to approve. Current approver: " + currentApprover.getApprover().getName());
        }

        // Approve
        // 변경 이력 추적을 위한 변경 전 값 저장
        Integer oldApprovalStatusCode = currentApprover.getApprovalStatus() != null 
                ? currentApprover.getApprovalStatus().getStatusCode() : null;
        String oldComment = currentApprover.getComment();
        
        CommonGateApproverStatus approvedStatus = commonGateApproverStatusRepository.findByStatusCode(1)
                .orElseThrow(() -> new RuntimeException("Gate approver status 'APPROVED' (code 1) not found"));
        currentApprover.setApprovalStatus(approvedStatus);
        currentApprover.setApprovedDate(LocalDateTime.now());
        if (comment != null && !comment.trim().isEmpty()) {
            currentApprover.setComment(comment.trim());
        }
        gateApproverRepository.save(currentApprover);
        
        // Audit 로그 저장
        try {
            auditService.logChange("gate_approvers", currentApprover.getId(), "approval_status_code",
                    oldApprovalStatusCode, approvedStatus.getStatusCode(), "UPDATE", approverId);
            if (comment != null && !comment.trim().isEmpty() && !comment.trim().equals(oldComment)) {
                auditService.logChange("gate_approvers", currentApprover.getId(), "comment",
                        oldComment, comment.trim(), "UPDATE", approverId);
            }
        } catch (Exception e) {
            log.error("[approveMeasure] Failed to save audit log: {}", e.getMessage(), e);
        }

        // Check if all approved
        boolean allApproved = approvers.stream()
                .allMatch(ga -> ga.getApprovalStatus().getStatusCode() == 1);

        if (allApproved) {
            // GateRequest 상태 변경 이력 추적
            Integer oldRequestStatusCode = gateRequest.getRequestStatus() != null 
                    ? gateRequest.getRequestStatus().getStatusCode() : null;
            
            CommonGateRequestStatus requestApprovedStatus = commonGateRequestStatusRepository.findByStatusCode(2)
                    .orElseThrow(() -> new RuntimeException("Gate request status 'APPROVED' (code 2) not found"));
            gateRequest.setRequestStatus(requestApprovedStatus);
            gateRequest.setApprovedDate(LocalDateTime.now());
            gateRequestRepository.save(gateRequest);
            
            // Audit 로그 저장 (GateRequest)
            try {
                auditService.logChange("gate_requests", gateRequest.getId(), "request_status_code",
                        oldRequestStatusCode, requestApprovedStatus.getStatusCode(), "UPDATE", approverId);
            } catch (Exception e) {
                log.error("[approveMeasure] Failed to save audit log for gate_request: {}", e.getMessage(), e);
            }

            // [Modified] 최종 승인 시 Gate Level 업데이트
            Integer targetGateLevel = gateRequest.getToGateCode();
            Integer oldGateLevel = measure.getGateLevel() != null ? measure.getGateLevel().getStatusCode() : null;
            
            CommonMeasureStatus nextStatus = commonMeasureStatusRepository.findByStatusCode(targetGateLevel)
                    .orElseThrow(
                            () -> new RuntimeException("Measure gate level (code " + targetGateLevel + ") not found"));
            measure.setGateLevel(nextStatus);
            measureRepository.save(measure);
            
            // Audit 로그 저장 (Measure gate_level)
            try {
                auditService.logChange("node_measures", measureId, "gate_level",
                        oldGateLevel, targetGateLevel, "UPDATE", approverId);
            } catch (Exception e) {
                log.error("[approveMeasure] Failed to save audit log for measure gate_level: {}", e.getMessage(), e);
            }
            
            log.info("[DEBUG] Measure Approved. Gate Level updated to {}", targetGateLevel);
        } else {
            // Update request status to IN_PROGRESS if it was SUBMITTED
            if (gateRequest.getRequestStatus().getStatusCode() == 0) {
                Integer oldRequestStatusCode = gateRequest.getRequestStatus().getStatusCode();
                CommonGateRequestStatus inProgressStatus = commonGateRequestStatusRepository.findByStatusCode(1)
                        .orElseThrow(
                                () -> new RuntimeException("Gate request status 'IN_PROGRESS' (code 1) not found"));
                gateRequest.setRequestStatus(inProgressStatus);
                gateRequestRepository.save(gateRequest);
                
                // Audit 로그 저장
                try {
                    auditService.logChange("gate_requests", gateRequest.getId(), "request_status_code",
                            oldRequestStatusCode, inProgressStatus.getStatusCode(), "UPDATE", approverId);
                } catch (Exception e) {
                    log.error("[approveMeasure] Failed to save audit log for gate_request status: {}", e.getMessage(), e);
                }
            }
        }

        return measureId;
    }

    @Transactional
    public Long rejectMeasure(Long measureId, String approverId, Integer approvalStep, String comment) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        Integer currentGateLevel = measure.getGateLevel() != null ? measure.getGateLevel().getStatusCode() : 0;
        Integer nextGateLevel = getNextStatusCode(currentGateLevel);

        if (nextGateLevel == null) {
            log.warn("Cannot reject measure at gateLevel: {} (no next stage)", currentGateLevel);
            throw new RuntimeException("Cannot reject measure at this gate level.");
        }

        // 현재 단계에서 다음 단계로의 승인 요청 찾기
        Optional<GateRequest> existingGateRequest = gateRequestRepository
                .findTopByMeasureIdAndFromGateCodeAndToGateCodeOrderByRegisteredDateDesc(
                        measureId, currentGateLevel, nextGateLevel);

        if (!existingGateRequest.isPresent()) {
            throw new RuntimeException("No pending approval request found for this measure.");
        }

        GateRequest gateRequest = existingGateRequest.get();

        // Validate Gate Request Status
        if (gateRequest.getRequestStatus().getStatusCode() == 2) { // APPROVED
            throw new RuntimeException("Request already approved.");
        }
        if (gateRequest.getRequestStatus().getStatusCode() >= 3) { // REJECTED/CANCELLED
            throw new RuntimeException("Request is already rejected or cancelled.");
        }

        // Find all approvers ordered
        List<GateApprover> approvers = gateApproverRepository
                .findByGateRequestIdOrderByApprovalOrderAsc(gateRequest.getId());

        // Find the first pending approver (same logic as approveMeasure)
        GateApprover currentApprover = null;
        if (approvalStep != null) {
            // approvalStep이 제공된 경우, 해당 단계의 승인자 찾기
            for (GateApprover ga : approvers) {
                if (ga.getApprovalOrder() != null && ga.getApprovalOrder().equals(approvalStep)) {
                    currentApprover = ga;
                    break;
                }
            }
        } else {
            // approvalStep이 없는 경우, 첫 번째 PENDING 승인자 찾기
            for (GateApprover ga : approvers) {
                if (ga.getApprovalStatus().getStatusCode() == 0) { // PENDING
                    currentApprover = ga;
                    break;
                }
            }
        }

        if (currentApprover == null) {
            throw new RuntimeException("No pending approver found for this measure.");
        }

        // Check if current user has ADMIN/PMO privilege to bypass sequential approval
        User approverUser = userRepository.findByIdWithPermission(approverId)
                .orElseThrow(() -> new RuntimeException("User not found: " + approverId));
        boolean hasPrivilege = approverUser.getPermission() != null &&
                ("ADM".equals(approverUser.getPermission().getPermissionName()) ||
                        "PMO".equals(approverUser.getPermission().getPermissionName()));

        // Check if current user is the approver (Sequential check)
        // ADMIN/PMO users can reject even if it's not their turn
        if (!hasPrivilege && !currentApprover.getApprover().getId().equals(approverId)) {
            throw new RuntimeException(
                    "It is not your turn to reject. Current approver: " + currentApprover.getApprover().getName());
        }

        // [Modified] ADMIN/PMO rejecting on behalf of someone else
        if (hasPrivilege && !currentApprover.getApprover().getId().equals(approverId)) {
            currentApprover.setApprover(approverUser);
        }

        // Reject
        // 변경 이력 추적을 위한 변경 전 값 저장
        Integer oldApprovalStatusCode = currentApprover.getApprovalStatus() != null 
                ? currentApprover.getApprovalStatus().getStatusCode() : null;
        String oldComment = currentApprover.getComment();
        
        CommonGateApproverStatus rejectedStatus = commonGateApproverStatusRepository.findByStatusCode(2)
                .orElseThrow(() -> new RuntimeException("Gate approver status 'REJECTED' (code 2) not found"));
        currentApprover.setApprovalStatus(rejectedStatus);
        currentApprover.setRejectedDate(LocalDateTime.now());
        if (comment != null && !comment.trim().isEmpty()) {
            currentApprover.setComment(comment.trim());
        }
        gateApproverRepository.save(currentApprover);
        
        // Audit 로그 저장 (GateApprover)
        try {
            auditService.logChange("gate_approvers", currentApprover.getId(), "approval_status_code",
                    oldApprovalStatusCode, rejectedStatus.getStatusCode(), "UPDATE", approverId);
            if (comment != null && !comment.trim().isEmpty() && !comment.trim().equals(oldComment)) {
                auditService.logChange("gate_approvers", currentApprover.getId(), "comment",
                        oldComment, comment.trim(), "UPDATE", approverId);
            }
        } catch (Exception e) {
            log.error("[rejectMeasure] Failed to save audit log: {}", e.getMessage(), e);
        }

        // Update Request Status to REJECTED
        Integer oldRequestStatusCode = gateRequest.getRequestStatus() != null 
                ? gateRequest.getRequestStatus().getStatusCode() : null;
        
        CommonGateRequestStatus requestRejectedStatus = commonGateRequestStatusRepository.findByStatusCode(3)
                .orElseThrow(() -> new RuntimeException("Gate request status 'REJECTED' (code 3) not found"));
        gateRequest.setRequestStatus(requestRejectedStatus);
        gateRequest.setRejectedDate(LocalDateTime.now());
        gateRequestRepository.save(gateRequest);
        
        // Audit 로그 저장 (GateRequest)
        try {
            auditService.logChange("gate_requests", gateRequest.getId(), "request_status_code",
                    oldRequestStatusCode, requestRejectedStatus.getStatusCode(), "UPDATE", approverId);
        } catch (Exception e) {
            log.error("[rejectMeasure] Failed to save audit log for gate_request: {}", e.getMessage(), e);
        }

        return measureId;
    }

    @Transactional
    public Long cancelApprovalRequest(Long measureId, String userId, String approvalStage) {
        Integer[] gateCodes = getGateCodesFromApprovalStage(approvalStage);
        if (gateCodes == null) {
            throw new RuntimeException("Invalid approval stage: " + approvalStage);
        }

        Optional<GateRequest> existingGateRequest = gateRequestRepository
                .findTopByMeasureIdAndFromGateCodeAndToGateCodeOrderByRegisteredDateDesc(
                        measureId, gateCodes[0], gateCodes[1]);

        if (!existingGateRequest.isPresent()) {
            throw new RuntimeException("No pending approval request found for this stage.");
        }

        GateRequest gateRequest = existingGateRequest.get();

        // Validate requester
        if (!gateRequest.getRequester().getId().equals(userId)) {
            throw new RuntimeException("Only the requester can cancel this request.");
        }

        // Validate Status
        int statusCode = gateRequest.getRequestStatus().getStatusCode();
        if (statusCode == 2) {
            throw new RuntimeException("Cannot cancel. Request is already approved.");
        }
        if (statusCode == 3 || statusCode == 4) {
            throw new RuntimeException("Request is already rejected or cancelled.");
        }

        // Cancel
        // 변경 이력 추적을 위한 변경 전 값 저장
        Integer oldRequestStatusCode = gateRequest.getRequestStatus() != null 
                ? gateRequest.getRequestStatus().getStatusCode() : null;
        
        CommonGateRequestStatus cancelledStatus = commonGateRequestStatusRepository.findByStatusCode(4)
                .orElseThrow(() -> new RuntimeException("Gate request status 'CANCELLED' (code 4) not found"));
        gateRequest.setRequestStatus(cancelledStatus);
        gateRequest.setRejectedDate(LocalDateTime.now()); // Using rejectedDate for cancellation date as well
        gateRequestRepository.save(gateRequest);
        
        // Audit 로그 저장 (GateRequest)
        try {
            auditService.logChange("gate_requests", gateRequest.getId(), "request_status_code",
                    oldRequestStatusCode, cancelledStatus.getStatusCode(), "UPDATE", userId);
        } catch (Exception e) {
            log.error("[cancelApprovalRequest] Failed to save audit log for gate_request: {}", e.getMessage(), e);
        }

        // Cancel all pending approvers
        CommonGateApproverStatus approverCancelledStatus = commonGateApproverStatusRepository.findByStatusCode(3)
                .orElseThrow(() -> new RuntimeException("Gate approver status 'CANCELLED' (code 3) not found"));
        List<GateApprover> approvers = gateApproverRepository
                .findByGateRequestIdOrderByApprovalOrderAsc(gateRequest.getId());
        for (GateApprover ga : approvers) {
            if (ga.getApprovalStatus().getStatusCode() == 0) {
                Integer oldApprovalStatusCode = ga.getApprovalStatus().getStatusCode();
                ga.setApprovalStatus(approverCancelledStatus);
                gateApproverRepository.save(ga);
                
                // Audit 로그 저장 (GateApprover)
                try {
                    auditService.logChange("gate_approvers", ga.getId(), "approval_status_code",
                            oldApprovalStatusCode, approverCancelledStatus.getStatusCode(), "UPDATE", userId);
                } catch (Exception e) {
                    log.error("[cancelApprovalRequest] Failed to save audit log for gate_approver: {}", e.getMessage(), e);
                }
            }
        }

        return measureId;
    }

    private Integer getNextStatusCode(Integer currentStatusCode) {
        if (currentStatusCode == null)
            return 1;
        if (currentStatusCode == 0)
            return 1;
        if (currentStatusCode == 1)
            return 2;
        if (currentStatusCode == 2)
            return 3;
        if (currentStatusCode == 3)
            return 4;
        return null; // End of process
    }
}
