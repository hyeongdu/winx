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
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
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
        // 승인건 조회
        Page<MeasureApproval> approvalPage = measureApprovalListQueryRepository.findAll(pageable, filter);
        List<MeasureApproval> approvals = approvalPage.getContent();
        if (approvals.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0L);
        }

        List<Long> nodeMeasureIds = approvals.stream()
                .map(MeasureApproval::getNodeMeasureId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        List<Long> approvalIds = approvals.stream().map(MeasureApproval::getId).toList();

        // 승인 건에 연결된 Measure 일괄 조회 (trackingId, name, measureOwnerId 등)
        Map<Long, NodeMeasure> measureMap = nodeMeasureIds.isEmpty() ? Map.of()
                : nodeMeasureJpaRepository.findAllById(nodeMeasureIds).stream()
                        .collect(Collectors.toMap(NodeMeasure::getId, m -> m, (a, b) -> a));
        // 레벨상향(00) 건의 from/to 레벨 코드 (요청 레벨 표시용)
        Map<Long, MeasureLevelApproval> levelByApprovalId = measureLevelApprovalJpaRepository.findByMeasureApprovalIdIn(approvalIds).stream()
                .collect(Collectors.toMap(MeasureLevelApproval::getMeasureApprovalId, la -> la, (a, b) -> a));

        // 상태=요청(00)인 승인자 = 현재 승인대기자 (승차승인 시 approval_order 최대인 1건)
        List<MeasureApprover> requestApprovers = measureApproverJpaRepository
                .findByMeasureApprovalIdInAndApprovalApproverStatusCodeOrderByMeasureApprovalIdAscApprovalOrderAsc(
                        approvalIds, ComApprovalApproverStatusCode.REQUEST.getCode());
        // 승인 건별 모든 승인자 (마지막 승인자 조회용)
        List<MeasureApprover> allApprovers = measureApproverJpaRepository.findByMeasureApprovalIdIn(approvalIds);

        // approval_id 별 현재 승인대기자 1건 (approval_order 최대인 REQUEST)
        Map<Long, MeasureApprover> currentApproverByApprovalId = requestApprovers.stream()
                .collect(Collectors.toMap(MeasureApprover::getMeasureApprovalId, ap -> ap,
                        (a, b) -> compareApprovalOrderMax(a, b)));
        // approval_id 별 마지막 승인한 승인자 1건 (APPROVED 중 approval_order 최대, 완료 건 표시용)
        Map<Long, MeasureApprover> lastApprovedByApprovalId = allApprovers.stream()
                .filter(ap -> ComApprovalApproverStatusCode.APPROVED.getCode().equals(ap.getApprovalApproverStatusCode()))
                .collect(Collectors.groupingBy(MeasureApprover::getMeasureApprovalId,
                        Collectors.collectingAndThen(Collectors.reducing((x, y) -> compareApprovalOrderMax(x, y)), opt -> opt.orElse(null))));

        // 승인 건별: 완료(01)면 마지막 승인자, 아니면 현재 승인대기자 기준으로 RawItem 생성
        List<ApprovalListRawItem> content = approvals.stream()
                .map(a -> toRawItem(a,
                        measureMap.get(a.getNodeMeasureId()),
                        levelByApprovalId.get(a.getId()),
                        ComApprovalStatusCode.APPROVED.getCode().equals(a.getApprovalStatusCode())
                                ? lastApprovedByApprovalId.get(a.getId())
                                : currentApproverByApprovalId.get(a.getId())))
                .toList();

        return new PageImpl<>(content, pageable, approvalPage.getTotalElements());
    }

    /**
     * MeasureApproval 한 건을 ApprovalListRawItem으로 변환.
     * <p>
     * 표시용 승인자 사용자 ID: 최종 승인 시 actualApproverId, 없으면 approverId.
     * Application 계층에서 이 ID로 User 조회 후 이름·직급 등을 보강한다.
     * </p>
     *
     * @param a              승인 건
     * @param m              연결된 Measure (없을 수 있음)
     * @param la             레벨상향 건일 때 MeasureLevelApproval (from/to)
     * @param displayApprover 화면에 표시할 승인자 (요청 중=현재 승인대기자, 완료=마지막 승인자)
     */
    private static ApprovalListRawItem toRawItem(MeasureApproval a, NodeMeasure m,
                                                 MeasureLevelApproval la, MeasureApprover displayApprover) {
        // 최종 승인 시 실제 승인한 사람(actualApproverId) 우선, 아니면 승인대기자(approverId)
        Long displayApproverUserId = displayApprover != null
                ? (displayApprover.getActualApproverId() != null ? displayApprover.getActualApproverId() : displayApprover.getApproverId())
                : null;
        // 요청 당시 레벨: measure_approval.measure_level_code 우선, 없으면 la.from
        String fromLevel = a.getMeasureLevelCode() != null ? a.getMeasureLevelCode() : (la != null ? la.getFromMeasureLevelCode() : null);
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
                .fromMeasureLevelCode(fromLevel)
                .toMeasureLevelCode(la != null ? la.getToMeasureLevelCode() : null)
                .approvalTypeCode(a.getApprovalTypeCode())
                .approvalStatusCode(a.getApprovalStatusCode())
                .displayApproverUserId(displayApproverUserId)
                .requestDate(a.getRequestDate())
                .approvedDate(a.getApprovedDate())
                .build();
    }

    /**
     * 승차승인에서 "현재 차례" 또는 "마지막 승인자" 선택 시 사용.
     * approval_order가 더 큰 쪽 반환 (같으면 a). null은 최소로 간주.
     */
    private static MeasureApprover compareApprovalOrderMax(MeasureApprover a, MeasureApprover b) {
        int orderA = a.getApprovalOrder() != null ? a.getApprovalOrder() : Integer.MIN_VALUE;
        int orderB = b.getApprovalOrder() != null ? b.getApprovalOrder() : Integer.MIN_VALUE;
        return orderA >= orderB ? a : b;
    }
}
