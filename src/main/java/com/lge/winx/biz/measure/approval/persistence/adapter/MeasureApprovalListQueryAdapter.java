package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalListQueryPort;
import com.lge.winx.biz.measure.approval.persistence.repository.MeasureApprovalListQueryRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * 전체 승인 목록 조회 Adapter.
 * <p>
 * Repository에서 승인 건·Measure·승인자 정보를 조회하여 원시 데이터(ApprovalListRawItem)만 조립해 반환.
 * 한글명·사용자 이름 보강은 Application 계층에서 처리.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalListQueryAdapter implements MeasureApprovalListQueryPort {

    private final MeasureApprovalListQueryRepository measureApprovalListQueryRepository;
    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;

    /**
     * 필터·페이징 조건에 맞는 승인 목록을 원시 데이터(RawItem) 페이지로 조회.
     * <p>
     * 1) Repository로 MeasureApproval 페이지 조회 후, 2) 연결된 NodeMeasure·MeasureLevelApproval·MeasureApprover
     * 를 일괄 조회하여, 3) 승인 건별로 현재 승인대기자(REQUEST) 또는 마지막 승인자(APPROVED)를 정한 뒤
     * RawItem으로 조립해 반환.
     * </p>
     *
     * @param pageable 페이징·정렬
     * @param filter   사업 ID, 본인 Measure 제한 여부, 기타 필터
     * @return ApprovalListRawItem 페이지 (코드·ID만 포함, 한글명·사용자명은 Application에서 보강)
     */
    @Override
    public Page<ApprovalListRawItem> findAll(Pageable pageable, ApprovalListQueryFilter filter) {
        Page<MeasureApproval> approvalPage = measureApprovalListQueryRepository.findAll(pageable, filter);
        List<MeasureApproval> approvals = approvalPage.getContent();
        if (approvals.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0L);
        }
        List<ApprovalListRawItem> content = toRawItemList(approvals, filter);
        return new PageImpl<>(content, pageable, approvalPage.getTotalElements());
    }

    @Override
    public List<ApprovalListRawItem> findAllForExport(ApprovalListQueryFilter filter) {
        List<MeasureApproval> approvals = measureApprovalListQueryRepository.findAllForExport(filter);
        return toRawItemList(approvals, filter);
    }

    /**
     * MeasureApproval 목록을 RawItem 목록으로 변환.
     * <p>
     * 1) 연관 Measure·MeasureLevelApproval·MeasureApprover 일괄 조회 후 맵 구성,
     * 2) 승인 건별로 표시용 상태(effectiveStatus)·표시용 승인자(displayApprover)를 결정,
     * 3) RawItem으로 조립해 반환.
     * </p>
     *
     * @param approvals 필터 조건으로 조회된 승인 건 목록
     * @param filter    사업 ID, 조회자 ID, PMO/Admin 여부 등 (displayApprover 결정에 사용)
     * @return ApprovalListRawItem 목록 (한글명·사용자명 보강은 Application 계층에서 수행)
     */
    private List<ApprovalListRawItem> toRawItemList(List<MeasureApproval> approvals, ApprovalListQueryFilter filter) {
        // --- 1. 연관 데이터 일괄 조회 ---
        List<Long> nodeMeasureIds = approvals.stream()
                .map(MeasureApproval::getNodeMeasureId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        List<Long> approvalIds = approvals.stream().map(MeasureApproval::getId).toList();

        // 연관 1) NodeMeasure: 승인 건이 속한 Measure (이름, 사업ID, Owner/Controller/Leader 등 역할 ID)
        Map<Long, NodeMeasure> measureMap = nodeMeasureIds.isEmpty() ? Map.of()
                : nodeMeasureJpaRepository.findAllById(nodeMeasureIds).stream()
                        .collect(Collectors.toMap(NodeMeasure::getId, m -> m, (a, b) -> a));
        // 연관 2) MeasureLevelApproval: 레벨상향 건의 from/to 레벨 (IL1→IL2 표시용)
        Map<Long, MeasureLevelApproval> levelByApprovalId = measureLevelApprovalJpaRepository.findByMeasureApprovalIdIn(approvalIds).stream()
                .collect(Collectors.toMap(MeasureLevelApproval::getMeasureApprovalId, la -> la, (a, b) -> a));

        // 연관 3) MeasureApprover: 승인대기(REQUEST)만 → 현재 차례 승인자 맵용
        List<MeasureApprover> requestApprovers = measureApproverJpaRepository
                .findByMeasureApprovalIdInAndApprovalApproverStatusCodeOrderByMeasureApprovalIdAscApprovalOrderAsc(
                        approvalIds, ComApprovalApproverStatusCode.REQUEST.getCode());
        // 연관 4) MeasureApprover: 전체(REQUEST+APPROVED) → effectiveStatus·마지막 승인자·조회자 승인 행 등 맵용
        List<MeasureApprover> allApprovers = measureApproverJpaRepository.findByMeasureApprovalIdIn(approvalIds);

        // --- 2. 승인 건별 맵 구성 (표시용 승인자 결정에 사용) ---
        // 승인 건당 "현재 승인대기자(REQUEST)" 1명 (동일 approval에 REQUEST가 여러 명이면 approval_order 최대)
        Map<Long, MeasureApprover> currentApproverByApprovalId = requestApprovers.stream()
                .collect(Collectors.toMap(MeasureApprover::getMeasureApprovalId, ap -> ap,
                        (a, b) -> compareApprovalOrderMax(a, b)));
        // 승인 건당 "마지막 승인한 사람(APPROVED 중 approval_order 최대)" 1명
        Map<Long, MeasureApprover> lastApprovedByApprovalId = allApprovers.stream()
                .filter(ap -> ComApprovalApproverStatusCode.APPROVED.getCode().equals(ap.getApprovalApproverStatusCode()))
                .collect(Collectors.groupingBy(MeasureApprover::getMeasureApprovalId,
                        Collectors.collectingAndThen(Collectors.reducing((x, y) -> compareApprovalOrderMax(x, y)), opt -> opt.orElse(null))));
        // 승인 건별 전체 승인자 목록 (effectiveStatus 계산용)
        Map<Long, List<MeasureApprover>> approversByApprovalId = allApprovers.stream()
                .collect(Collectors.groupingBy(MeasureApprover::getMeasureApprovalId));

        // --- 3. 조회자 컨텍스트 ---
        Long contextUserId = filter != null ? filter.getContextUserId() : null;
        boolean viewerIsPmoOrAdmin = filter != null && filter.isViewerIsPmoOrAdmin();
        // 조회자가 "직접 승인 완료(APPROVED)"한 건만 모은 맵 (승인 건당 1건, 동일 건에 여러 번 승인 시 order 최대)
        Map<Long, MeasureApprover> viewerApprovedByApprovalId = (contextUserId != null ? allApprovers.stream()
                .filter(ap -> ComApprovalApproverStatusCode.APPROVED.getCode().equals(ap.getApprovalApproverStatusCode())
                        && contextUserId.equals(ap.getActualApproverId()))
                .collect(Collectors.toMap(MeasureApprover::getMeasureApprovalId, ap -> ap, (x, y) -> compareApprovalOrderMax(x, y))) : Map.of());

        // --- 4. 승인 건별 RawItem 조립 ---
        return approvals.stream()
                .map(a -> {
                    // 4-1. 표시용 전체 상태(effectiveStatus): PMO/Admin은 measure_approver 단계 기준으로 "요청/승인" 통일
                    List<MeasureApprover> approversForThis = approversByApprovalId.getOrDefault(a.getId(), List.of());
                    String effectiveStatus = a.getApprovalStatusCode();
                    if (viewerIsPmoOrAdmin && !approversForThis.isEmpty()) {
                        boolean anyRequest = approversForThis.stream().anyMatch(ap -> ComApprovalApproverStatusCode.REQUEST.getCode().equals(ap.getApprovalApproverStatusCode()));
                        boolean allApproved = approversForThis.stream().allMatch(ap -> ComApprovalApproverStatusCode.APPROVED.getCode().equals(ap.getApprovalApproverStatusCode()));
                        if (anyRequest) {
                            effectiveStatus = ComApprovalStatusCode.REQUEST.getCode();
                        } else if (allApproved) {
                            effectiveStatus = ComApprovalStatusCode.APPROVED.getCode();
                        }
                    }

                    // 4-2. 화면에 표시할 승인자(displayApprover): "현재 차례" vs "마지막 승인자" vs "내가 승인한 행"
                    MeasureApprover displayApprover;
                    if (ComApprovalStatusCode.APPROVED.getCode().equals(effectiveStatus)) {
                        // 전체 완료: 조회자가 승인한 행 우선, 없으면 마지막 승인자
                        displayApprover = viewerApprovedByApprovalId.getOrDefault(a.getId(), lastApprovedByApprovalId.get(a.getId()));
                    } else {
                        // 미완료(요청 중): 역할에 따라 표시할 승인자 다름
                        NodeMeasure mForRole = measureMap.get(a.getNodeMeasureId());
                        String roleOnMeasure = computeViewerRoleOnMeasure(mForRole, contextUserId);
                        Role viewerRoleOnMeasure = Role.fromCode(roleOnMeasure);
                        // Controller/Leader는 "내가 이미 승인한 단계"가 있으면 그 행을 보여주고, 없으면 현재 승인대기자
                        boolean viewerIsControllerOrLeader = viewerRoleOnMeasure == Role.MODULE_CONTROLLER || viewerRoleOnMeasure == Role.MODULE_LEADER;
                        if (viewerIsPmoOrAdmin || !viewerIsControllerOrLeader) {
                            // PMO/Admin 또는 Owner/BoardCoach 등: 항상 "현재 승인대기자"만 표시
                            displayApprover = currentApproverByApprovalId.get(a.getId());
                        } else {
                            // Controller/Leader: 이미 내가 승인한 건이 있으면 그 행 표시, 없으면 현재 승인대기자
                            displayApprover = viewerApprovedByApprovalId.containsKey(a.getId())
                                    ? viewerApprovedByApprovalId.get(a.getId())
                                    : currentApproverByApprovalId.get(a.getId());
                        }
                    }
                    // 헤더 승인취소(04)일 때 REQUEST 행이 없어 displayApprover가 비는 경우 → 승인취소 처리된 approver 행(03)으로 표시
                    if (displayApprover == null && ComApprovalStatusCode.APPROVAL_CANCELLED.getCode().equals(a.getApprovalStatusCode())) {
                        displayApprover = approversForThis.stream()
                                .filter(ap -> ComApprovalApproverStatusCode.APPROVAL_CANCELLED.getCode()
                                        .equals(ap.getApprovalApproverStatusCode()))
                                .reduce(MeasureApprovalListQueryAdapter::compareApprovalOrderMax)
                                .orElse(null);
                    }
                    return toRawItem(a, measureMap.get(a.getNodeMeasureId()), levelByApprovalId.get(a.getId()), displayApprover,
                            contextUserId, effectiveStatus, viewerIsPmoOrAdmin);
                })
                .toList();
    }

    /**
     * MeasureApproval 한 건을 ApprovalListRawItem으로 변환.
     * <p>
     * 표시용 승인자 사용자 ID: 승인 완료 행이면 actualApproverId, 승인대기 행이면 approverId.
     * viewerRoleOnMeasure: 조회자가 이 measure에서 보는 역할 코드 (Role.code 01~04). UI 단계별 노출용, API 응답 미노출.
     * </p>
     *
     * @param a              승인 건
     * @param m              연결된 Measure (없을 수 있음)
     * @param la             레벨상향 건일 때 MeasureLevelApproval (from/to)
     * @param displayApprover 화면에 표시할 승인자 (호출부에서 역할·상태에 따라 결정된 "현재 차례" 또는 "내가 승인한 행" 등)
     * @param contextUserId  조회자 사용자 ID (viewerRoleOnMeasure·showingViewerApprovedRow 계산용, null이면 역할 미설정)
     * @param effectiveStatus 호출부에서 이미 계산한 표시용 전체 상태 (PMO/Admin이면 measure_approver 기준, 아니면 measure_approval 기준)
     * @param viewerIsPmoOrAdmin true면 표시 상태는 항상 effectiveStatus 유지 (PMO/Admin은 전체 단계 기준으로만 "요청/승인" 표시)
     */
    private static ApprovalListRawItem toRawItem(MeasureApproval a, NodeMeasure m,
                                                 MeasureLevelApproval la, MeasureApprover displayApprover,
                                                 Long contextUserId, String effectiveStatus, boolean viewerIsPmoOrAdmin) {
        // 표시용 승인자 사용자 ID: 승인 완료된 행이면 실제 승인자(actualApproverId), 승인대기 행이면 예정 승인자(approverId)
        Long displayApproverUserId = displayApprover != null
                ? (displayApprover.getActualApproverId() != null ? displayApprover.getActualApproverId() : displayApprover.getApproverId())
                : null;
        // 미완료 건인데 displayApprover가 "내가 승인한 행"일 때 → 일반 사용자(비 PMO/Admin)에게만 해당 행을 "승인 완료"처럼 보이게 함 (승인상태=승인, 승인일=내가 승인한 날짜). PMO/Admin은 전체 상태(effectiveStatus)만 표시.
        boolean showingViewerApprovedRow = !viewerIsPmoOrAdmin && !ComApprovalStatusCode.APPROVED.getCode().equals(effectiveStatus)
                && displayApprover != null && contextUserId != null
                && ComApprovalApproverStatusCode.APPROVED.getCode().equals(displayApprover.getApprovalApproverStatusCode())
                && contextUserId.equals(displayApprover.getActualApproverId());
        String displayApprovalStatusCode = showingViewerApprovedRow ? ComApprovalStatusCode.APPROVED.getCode() : effectiveStatus;
        LocalDateTime displayApprovedDate = showingViewerApprovedRow ? displayApprover.getApprovedDate() : a.getApprovedDate();
        // from = 요청 당시 Measure 레벨. to = 레벨상향 건일 때 목표 레벨 (IL1→IL2 표시용)
        return ApprovalListRawItem.builder()
                .requestId(a.getId())
                .approvalId(displayApprover != null ? displayApprover.getId() : null)
                .businessId(m != null ? m.getNodeBusinessId() : null)
                .measureId(a.getNodeMeasureId())
                .measureTrackingId(m != null ? m.getTrackingId() : null)
                .measureName(m != null ? m.getName() : null)
                .comment(a.getComment())
                .approverComment(displayApprover != null ? displayApprover.getComment() : null)
                .measureOwnerId(m != null ? m.getMeasureOwnerId() : null)
                .measureDepartmentCode(m != null ? m.getDepartmentCode() : null)
                .fromMeasureLevelCode(a.getMeasureLevelCode())
                .toMeasureLevelCode(la != null ? la.getToMeasureLevelCode() : null)
                .nodeMeasureCurrentLevelCode(m != null ? m.getMeasureLevelCode() : null)
                .approvalTypeCode(a.getApprovalTypeCode())
                .approvalStatusCode(displayApprovalStatusCode)
                .displayApproverUserId(displayApproverUserId)
                .viewerRoleOnMeasure(computeViewerRoleOnMeasure(m, contextUserId))
                .currentApproverOrder(displayApprover != null ? displayApprover.getApprovalOrder() : null)
                .requestDate(a.getRequestDate())
                .approverRequestedDate(displayApprover != null ? displayApprover.getRequestedDate() : null)
                .approvedDate(displayApprovedDate)
                .boardCoachId(m != null ? m.getBoardCoachId() : null)
                .pmoId(m != null ? m.getPmoId() : null)
                .moduleControllerId(m != null ? m.getModuleControllerId() : null)
                .moduleLeaderId(m != null ? m.getModuleLeaderId() : null)
                .isSecure(m != null ? m.getIsSecure() : null)
                .build();
    }

    /**
     * 조회자가 해당 Measure에서 갖는 역할 코드(Role.code)를 반환.
     * <p>
     * 한 사용자가 여러 역할을 가질 수 있을 때 우선순위: MODULE_CONTROLLER &gt; MODULE_LEADER &gt; BOARD_COACH &gt; MEASURE_OWNER.
     * 반환값은 Role.code("01"~"04")만 사용(PMO/Admin 제외). API 응답에는 미노출, UI 단계별 노출 제어용.
     * </p>
     *
     * @param m             Measure (null이면 null 반환)
     * @param contextUserId 조회자 사용자 ID (null이면 null 반환)
     * @return Role.code 문자열 ("01"~"04") 또는 해당 없을 때 null
     */
    private static String computeViewerRoleOnMeasure(NodeMeasure m, Long contextUserId) {
        if (m == null || contextUserId == null) {
            return null;
        }
        if (contextUserId.equals(m.getModuleControllerId())) {
            return Role.MODULE_CONTROLLER.getCode();
        }
        if (contextUserId.equals(m.getModuleLeaderId())) {
            return Role.MODULE_LEADER.getCode();
        }
        if (contextUserId.equals(m.getBoardCoachId())) {
            return Role.BOARD_COACH.getCode();
        }
        if (contextUserId.equals(m.getMeasureOwnerId())) {
            return Role.MEASURE_OWNER.getCode();
        }
        return null;
    }

    /**
     * 승차승인에서 "현재 차례" 또는 "마지막 승인자"를 고를 때 사용.
     * approval_order가 더 큰 쪽을 반환 (같으면 a). null은 최소로 간주.
     *
     * @param a 승인자 A
     * @param b 승인자 B
     * @return approval_order가 더 큰 쪽 (동일 시 a)
     */
    private static MeasureApprover compareApprovalOrderMax(MeasureApprover a, MeasureApprover b) {
        int orderA = a.getApprovalOrder() != null ? a.getApprovalOrder() : Integer.MIN_VALUE;
        int orderB = b.getApprovalOrder() != null ? b.getApprovalOrder() : Integer.MIN_VALUE;
        return orderA >= orderB ? a : b;
    }
}
