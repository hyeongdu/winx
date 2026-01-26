package com.lge.winx.old.feature.measure.approval;

import com.lge.winx.old.domain.common.CommonGateApproverStatus;
import com.lge.winx.old.feature.measure.approval.dto.ApprovalHistoryDto;
import com.lge.winx.old.feature.measure.approval.dto.ApproveMeasureRequest;
import com.lge.winx.old.feature.measure.common.dto.MeasureDetailDto;
import com.lge.winx.old.feature.measure.approval.dto.MyApprovalsDto;
import com.lge.winx.old.feature.commoncode.repository.CommonGateApproverStatusRepository;
import com.lge.winx.old.feature.measure.list.MeasureListService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/v1/measures")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    private final MeasureListService measureListService;

    private final CommonGateApproverStatusRepository commonGateApproverStatusRepository;

    /**
     * 내가 승인요청한 Measure 목록 조회 (페이징 지원)
     */
    @GetMapping("/my-approvals")
    public ResponseEntity<Page<MyApprovalsDto>> getMyApprovals(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long folderId,
            @RequestParam(required = false) String statusFilter,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String searchText) {
        log.info("========================================");
        log.info(
                "[DEBUG] getMyApprovals API called - page: {}, size: {}, folderId: {}, statusFilter: {}, startDate: {}, endDate: {}, searchText: {}",
                page, size, folderId, statusFilter, startDate, endDate, searchText);
        log.info("[DEBUG] Request URI: {}", request.getRequestURI());

        String userId = (String) request.getAttribute("userId");
        log.info("[DEBUG] userId from request: {}", userId);

        if (userId == null) {
            log.warn("[DEBUG] userId is null - returning 401");
            return ResponseEntity.status(410).build(); // 인증 실패
        }

        String permissionCode = (String) request.getAttribute("permissionCode");
        log.info("[DEBUG] permissionCode from request: {}", permissionCode);

        Pageable pageable = PageRequest.of(page, size, Sort.by("registeredDate").descending());
        log.info(
                "[DEBUG] Calling measureService.getMyApprovalsPage(userId={}, permissionCode={}, page={}, size={}, folderId={}, statusFilter={}, startDate={}, endDate={}, searchText={})",
                userId, permissionCode, page, size, folderId, statusFilter, startDate, endDate, searchText);
        Page<MyApprovalsDto> approvals = approvalService.getMyApprovalsPage(
                userId, permissionCode, folderId, statusFilter, startDate, endDate, searchText, pageable);
        log.info("[DEBUG] Returned {} approvals (total: {})", approvals.getContent().size(),
                approvals.getTotalElements());
        log.info("========================================");

        return ResponseEntity.ok(approvals);
    }

    /**
     * Measure의 승인 이력 조회 (계층 구조)
     * gate_requests 정보 하위에 gate_approvers 정보를 포함하여 반환
     */
    @GetMapping("/{measureId}/approvals")
    public ResponseEntity<List<ApprovalHistoryDto>> getApprovalHistory(@PathVariable Long measureId) {
        List<ApprovalHistoryDto> approvals = approvalService.getApprovalHistory(measureId);
        return ResponseEntity.ok(approvals);
    }

    /**
     * Gate Approver Status 목록 조회 (status_code 오름차순)
     */
    @GetMapping("/approval-statuses")
    public ResponseEntity<List<CommonGateApproverStatus>> getApprovalStatuses() {
        List<CommonGateApproverStatus> statuses = commonGateApproverStatusRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(CommonGateApproverStatus::getStatusCode))
                .collect(Collectors.toList());
        return ResponseEntity.ok(statuses);
    }

    /**
     * Measure 승인 처리
     */
    @PostMapping("/approve")
    public ResponseEntity<MeasureDetailDto> approveMeasure(
            HttpServletRequest request,
            @RequestBody ApproveMeasureRequest approveRequest) {
        String userId = (String) request.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).build(); // 인증 실패
        }

        Long measureId = approvalService.approveMeasure(
                approveRequest.getMeasureId(),
                approveRequest.getApproverId() != null ? approveRequest.getApproverId() : userId,
                approveRequest.getComment());
        MeasureDetailDto approvedMeasure = measureListService.getMeasureDetail(measureId);
        return ResponseEntity.ok(approvedMeasure);
    }

    /**
     * Measure 반려 처리
     */
    @PostMapping("/reject")
    public ResponseEntity<MeasureDetailDto> rejectMeasure(
            HttpServletRequest request,
            @RequestBody ApproveMeasureRequest rejectRequest) {
        String userId = (String) request.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).build(); // 인증 실패
        }

        Long measureId = approvalService.rejectMeasure(
                rejectRequest.getMeasureId(),
                rejectRequest.getApproverId() != null ? rejectRequest.getApproverId() : userId,
                rejectRequest.getApprovalStep(),
                rejectRequest.getComment());
        MeasureDetailDto rejectedMeasure = measureListService.getMeasureDetail(measureId);
        return ResponseEntity.ok(rejectedMeasure);
    }

    /**
     * Measure 승인 요청 취소 처리
     */
    @PostMapping("/cancel")
    public ResponseEntity<MeasureDetailDto> cancelApprovalRequest(
            HttpServletRequest request,
            @RequestBody ApproveMeasureRequest cancelRequest) {
        String userId = (String) request.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).build(); // 인증 실패
        }

        Long measureId = approvalService.cancelApprovalRequest(
                cancelRequest.getMeasureId(),
                userId,
                cancelRequest.getApprovalStage());
        MeasureDetailDto cancelledMeasure = measureListService.getMeasureDetail(measureId);
        return ResponseEntity.ok(cancelledMeasure);
    }
}
