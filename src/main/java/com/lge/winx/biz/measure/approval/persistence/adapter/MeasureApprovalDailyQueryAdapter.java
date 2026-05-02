package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDailyQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 레벨상향 승인 일배치(메일/알림)용 승인 요청 조회 Adapter.
 * <p>
 * 요청(REQUEST) 상태이면서 유형이 레벨상향(LEVEL_UP)인 measure_approval 건만 조회하며,
 * 각 건당 현재 차례 승인자(REQUEST 상태 중 approval_order 최대 1명)와 to_measure_level_code를
 * 조립하여 PendingApprovalItem 목록으로 반환한다.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalDailyQueryAdapter implements MeasureApprovalDailyQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;
    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    /**
     * 일배치에서 메일/알림 발송 대상이 되는 레벨상향 승인 요청 건 목록 조회.
     * approval 상태=REQUEST, 유형=LEVEL_UP, approval당 현재 승인자(approval_order 최대 1건) 기준으로 조립한다.
     *
     * @return 승인 건·Measure 정보·toMeasureLevelCode·현재 승인자 userId가 담긴 PendingApprovalItem 목록
     */
    @Override
    public List<PendingApprovalItem> findAllPendingApprovalsForDailyJob() {
        // 1) 요청 상태(REQUEST) + 레벨상향(LEVEL_UP)만 조회 (일배치는 레벨상향에 대해서만 수행)
        List<MeasureApproval> approvals = measureApprovalJpaRepository.findAll().stream()
                .filter(a -> ComApprovalStatusCode.REQUEST.getCode().equals(a.getApprovalStatusCode()))
                .filter(a -> ComApprovalTypeCode.LEVEL_UP.getCode().equals(a.getApprovalTypeCode()))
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

        // measure_level_approval 조회 → approvalId → toMeasureLevelCode (일배치는 LEVEL_UP만 오므로 전건 조회)
        List<Long> approvalIdsForLevel = approvals.stream().map(MeasureApproval::getId).toList();
        Map<Long, String> toLevelByApprovalId = measureLevelApprovalJpaRepository.findByMeasureApprovalIdIn(approvalIdsForLevel).stream()
                        .collect(Collectors.toMap(MeasureLevelApproval::getMeasureApprovalId, MeasureLevelApproval::getToMeasureLevelCode, (a, b) -> a));

        // 3) 승인 건 + Measure + 현재 승인자로 PendingApprovalItem 조립 (Measure 미존재·비활성·승인자 없음이면 제외)
        return approvals.stream()
                .map(a -> {
                    NodeMeasure measure = measureMap.get(a.getNodeMeasureId());
                    MeasureApprover approver = currentApproverByApprovalId.get(a.getId());
                    Long currentApproverUserId = approver != null ? approver.getApproverId() : null;
                    if (measure == null || !Boolean.TRUE.equals(measure.getIsActive()) || currentApproverUserId == null) {
                        return null;
                    }
                    String toMeasureLevelCode = toLevelByApprovalId.get(a.getId());
                    return PendingApprovalItem.builder()
                            .measureApprovalId(a.getId())
                            .nodeMeasureId(a.getNodeMeasureId())
                            .nodeBusinessId(measure.getNodeBusinessId())
                            .measureTrackingId(measure.getTrackingId())
                            .measureName(measure.getName())
                            .approvalTypeCode(a.getApprovalTypeCode())
                            .toMeasureLevelCode(toMeasureLevelCode)
                            .requesterId(a.getRequesterId())
                            .currentApproverUserId(currentApproverUserId)
                            .build();
                })
                .filter(item -> item != null)
                .toList();
    }
}

