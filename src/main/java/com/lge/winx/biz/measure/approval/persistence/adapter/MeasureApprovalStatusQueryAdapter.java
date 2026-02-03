package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalStatusDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalStatusQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * measure별 승인 요청 상태 조회 Adapter (Persistence).
 * nodeMeasureId + from 레벨(measure_level_code)로, from_measure_level_code가 해당 코드인 건 중
 * request_count가 가장 높은 승인 건의 상태 조회. 없으면 empty.
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalStatusQueryAdapter implements MeasureApprovalStatusQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;

    @Override
    public Optional<MeasureApprovalStatusDto> findCurrentRequestApprovalByMeasureIdAndFromLevel(Long nodeMeasureId,
                                                                                                String fromMeasureLevelCode) {
        List<MeasureApproval> approvals = measureApprovalJpaRepository
                .findByNodeMeasureIdAndApprovalTypeCode(nodeMeasureId, ComApprovalTypeCode.LEVEL_UP.getCode());
        if (approvals.isEmpty()) {
            return Optional.empty();
        }
        List<Long> approvalIds = approvals.stream().map(MeasureApproval::getId).toList();
        // from_measure_level_code가 해당 레벨인 승인 건만
        List<MeasureLevelApproval> levelApprovalsForFrom = measureLevelApprovalJpaRepository
                .findByFromMeasureLevelCodeAndMeasureApprovalIdIn(fromMeasureLevelCode, approvalIds);
        if (levelApprovalsForFrom.isEmpty()) {
            return Optional.empty();
        }
        Map<Long, MeasureLevelApproval> approvalIdToLevel = levelApprovalsForFrom.stream()
                .collect(Collectors.toMap(MeasureLevelApproval::getMeasureApprovalId, la -> la, (a, b) -> a));
        // request_count가 가장 높은 건
        Optional<MeasureApproval> best = approvals.stream()
                .filter(a -> approvalIdToLevel.containsKey(a.getId()))
                .max(Comparator.comparing(MeasureApproval::getRequestCount, Comparator.nullsFirst(Comparator.naturalOrder())));
        if (best.isEmpty()) {
            return Optional.empty();
        }
        MeasureApproval a = best.get();
        MeasureLevelApproval la = approvalIdToLevel.get(a.getId());
        return Optional.of(MeasureApprovalStatusDto.builder()
                .nodeMeasureId(a.getNodeMeasureId())
                .measureApprovalId(a.getId())
                .approvalStatusCode(a.getApprovalStatusCode())
                .fromMeasureLevelCode(la.getFromMeasureLevelCode())
                .toMeasureLevelCode(la.getToMeasureLevelCode())
                .requestDate(a.getRequestDate())
                .build());
    }
}
