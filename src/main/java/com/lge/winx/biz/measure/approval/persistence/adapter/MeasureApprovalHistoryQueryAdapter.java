package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryQueryResult;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryRowDto;
import com.lge.winx.biz.measure.approval.application.dto.ApproverInfoDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprovalHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalHistoryJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * measure + level별 승인 이력 조회 Adapter (Persistence).
 * "그때 당시 레벨(measure_approval.measure_level_code)"에서 이루어진 승인 내역만 조회.
 * 레벨상향·DROP·권한이관 구분 없이, 당시 레벨이 요청한 fromMeasureLevelCode와 같은 건만 포함.
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalHistoryQueryAdapter implements MeasureApprovalHistoryQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;
    private final MeasureApprovalHistoryJpaRepository measureApprovalHistoryJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;

    @Override
    public ApprovalHistoryQueryResult findApprovalHistoryByMeasureIdAndFromLevel(Long nodeMeasureId,
                                                                                 String fromMeasureLevelCode) {
        // 1) 해당 measure의 레벨상향·DROP·권한이관 승인 건 전부 조회 후, "그때 당시 레벨(measure_level_code)"이 요청 레벨과 같은 것만 사용
        List<MeasureApproval> levelUp = measureApprovalJpaRepository
                .findByNodeMeasureIdAndApprovalTypeCode(nodeMeasureId, ComApprovalTypeCode.LEVEL_UP.getCode());
        List<MeasureApproval> drop = measureApprovalJpaRepository
                .findByNodeMeasureIdAndApprovalTypeCode(nodeMeasureId, ComApprovalTypeCode.DROP.getCode());
        List<MeasureApproval> authTransfer = measureApprovalJpaRepository
                .findByNodeMeasureIdAndApprovalTypeCode(nodeMeasureId, ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode());
        List<MeasureApproval> approvalsForLevel = Stream.of(levelUp, drop, authTransfer)
                .flatMap(List::stream)
                .filter(a -> fromMeasureLevelCode.equals(a.getMeasureLevelCode()))
                .toList();
        if (approvalsForLevel.isEmpty()) {
            return new ApprovalHistoryQueryResult(List.of(), Map.of());
        }
        List<Long> approvalIdsAll = approvalsForLevel.stream().map(MeasureApproval::getId).toList();
        Map<Long, String> approvalIdToType = new HashMap<>();
        approvalsForLevel.forEach(a -> approvalIdToType.put(a.getId(), a.getApprovalTypeCode()));
        // 2) toLevelCode: measure_level_approval 있으면 to레벨, 없으면 당시 레벨(measure_level_code)
        Map<Long, String> approvalIdToLevelCode = new HashMap<>();
        List<MeasureLevelApproval> levelApprovals = measureLevelApprovalJpaRepository.findByMeasureApprovalIdIn(approvalIdsAll);
        Map<Long, String> levelApprovalToLevel = levelApprovals.stream()
                .collect(Collectors.toMap(MeasureLevelApproval::getMeasureApprovalId,
                        MeasureLevelApproval::getToMeasureLevelCode, (a, b) -> a));
        approvalsForLevel.forEach(a -> approvalIdToLevelCode.put(a.getId(),
                levelApprovalToLevel.getOrDefault(a.getId(), a.getMeasureLevelCode())));
        // 3) measure_approval_history: 이력 조회 (reg_dtm 오름차순)
        List<MeasureApprovalHistory> histories = measureApprovalHistoryJpaRepository
                .findByMeasureApprovalIdInOrderByRegDtmAsc(approvalIdsAll);
        List<Long> approverIds = histories.stream()
                .map(MeasureApprovalHistory::getMeasureApproverId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        Map<Long, ApproverInfoDto> approverMap = approverIds.isEmpty() ? Map.of()
                : measureApproverJpaRepository.findAllById(approverIds).stream()
                        .collect(Collectors.toMap(MeasureApprover::getId,
                                a -> new ApproverInfoDto(a.getId(), a.getApprovalOrder()), (a, b) -> a));
        List<ApprovalHistoryRowDto> rows = histories.stream()
                .map(h -> toRowDto(h,
                        approvalIdToLevelCode.get(h.getMeasureApprovalId()),
                        approvalIdToType.get(h.getMeasureApprovalId())))
                .toList();
        return new ApprovalHistoryQueryResult(rows, approverMap);
    }

    private static ApprovalHistoryRowDto toRowDto(MeasureApprovalHistory h, String toLevelCode, String approvalTypeCode) {
        return ApprovalHistoryRowDto.builder()
                .approvalLogTypeCode(h.getApprovalLogTypeCode())
                .comment(h.getComment())
                .actorId(h.getRegId())
                .measureApprovalId(h.getMeasureApprovalId())
                .measureApproverId(h.getMeasureApproverId())
                .regDtm(h.getRegDtm())
                .toLevelCode(toLevelCode)
                .approvalTypeCode(approvalTypeCode)
                .build();
    }

    @Override
    public List<MeasureApprovalHistory> findByIdIn(List<Long> ids) {
        return measureApprovalHistoryJpaRepository.findAllById(ids);
    }
}
