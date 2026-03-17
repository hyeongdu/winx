package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDailyQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 승인 일배치(메일/알림)용 승인 요청 조회 Adapter.
 * <p>
 * 요청(REQUEST) 상태인 measure_approval 건과, 각 건당 현재 차례 승인자(REQUEST 상태 중 approval_order 최대 1명)를
 * 조회하여 PendingApprovalItem 목록으로 반환한다. 레벨상향 순차 승인(IL1→IL2 등)도 동일 로직으로 현재 승인자만 포함된다.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalDailyQueryAdapter implements MeasureApprovalDailyQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;
    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    /**
     * 일배치에서 메일/알림 발송 대상이 되는 승인 요청 건 목록 조회.
     * approval 상태=REQUEST, approval당 현재 승인자(approval_order 최대 1건) 기준으로 조립한다.
     *
     * @return 승인 건·Measure 정보·현재 승인자 userId가 담긴 PendingApprovalItem 목록
     */
    @Override
    public List<PendingApprovalItem> findAllPendingApprovalsForDailyJob() {
        // 1) 요청 상태(REQUEST) 승인 건 전체 조회
        List<MeasureApproval> approvals = measureApprovalJpaRepository.findAll().stream()
                .filter(a -> ComApprovalStatusCode.REQUEST.getCode().equals(a.getApprovalStatusCode()))
                .toList();
        if (approvals.isEmpty()) {
            return List.of();
        }

        List<Long> approvalIds = approvals.stream().map(MeasureApproval::getId).toList();
        List<Long> nodeMeasureIds = approvals.stream()
                .map(MeasureApproval::getNodeMeasureId)
                .filter(id -> id != null)
                .distinct()
                .toList();

        // 2) Measure / Approver 일괄 조회 (approval당 REQUEST 상태 중 approval_order 최대인 1건만 DB 조회)
        Map<Long, NodeMeasure> measureMap = nodeMeasureIds.isEmpty() ? Map.of()
                : nodeMeasureJpaRepository.findAllById(nodeMeasureIds).stream()
                        .collect(Collectors.toMap(NodeMeasure::getId, m -> m, (a, b) -> a));

        // approval당 REQUEST 상태이면서 approval_order가 최대인 승인자 1건씩만 조회 (순차 승인 시 현재 차례 승인자)
        List<MeasureApprover> currentApprovers = measureApproverJpaRepository
                .findCurrentRequestApproversByMeasureApprovalIdIn(approvalIds, ComApprovalApproverStatusCode.REQUEST.getCode());

        // approval id → 현재 승인자(MeasureApprover) 맵 (이후 PendingApprovalItem 조립 시 사용)
        Map<Long, MeasureApprover> currentApproverByApprovalId = currentApprovers.stream()
                .collect(Collectors.toMap(MeasureApprover::getMeasureApprovalId, ap -> ap, (a, b) -> a));

        // 3) 승인 건 + Measure + 현재 승인자로 PendingApprovalItem 조립 (Measure/승인자 없으면 제외)
        return approvals.stream()
                .map(a -> {
                    NodeMeasure measure = measureMap.get(a.getNodeMeasureId());
                    MeasureApprover approver = currentApproverByApprovalId.get(a.getId());
                    Long currentApproverUserId = approver != null ? approver.getApproverId() : null;
                    if (measure == null || currentApproverUserId == null) {
                        return null;
                    }
                    return PendingApprovalItem.builder()
                            .measureApprovalId(a.getId())
                            .nodeMeasureId(a.getNodeMeasureId())
                            .nodeBusinessId(measure.getNodeBusinessId())
                            .measureTrackingId(measure.getTrackingId())
                            .measureName(measure.getName())
                            .approvalTypeCode(a.getApprovalTypeCode())
                            .requesterId(a.getRequesterId())
                            .currentApproverUserId(currentApproverUserId)
                            .build();
                })
                .filter(item -> item != null)
                .toList();
    }
}

