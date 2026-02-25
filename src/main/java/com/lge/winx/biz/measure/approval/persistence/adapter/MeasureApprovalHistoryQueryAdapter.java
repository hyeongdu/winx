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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * measure + level별 승인 이력 조회 Adapter (Persistence).
 * 조회 + 단순 매핑만 수행. 사용자 보강·역할 해석은 애플리케이션 서비스에서 수행.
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
        // 1) measure_approval: 해당 measure의 레벨상향(LEVEL_UP) 승인 건들의 ID 수집
        List<Long> approvalIds = measureApprovalJpaRepository
                .findByNodeMeasureIdAndApprovalTypeCode(nodeMeasureId, ComApprovalTypeCode.LEVEL_UP.getCode())
                .stream()
                .map(MeasureApproval::getId)
                .toList();
        if (approvalIds.isEmpty()) {
            return new ApprovalHistoryQueryResult(List.of(), Map.of());
        }
        // 2) measure_level_approval: 위 승인들 중 from 레벨이 요청한 fromMeasureLevelCode인 단계만 조회
        List<MeasureLevelApproval> levelApprovalsForLevel = measureLevelApprovalJpaRepository
                .findByFromMeasureLevelCodeAndMeasureApprovalIdIn(fromMeasureLevelCode, approvalIds);
        List<Long> approvalIdsForLevel = levelApprovalsForLevel.stream()
                .map(MeasureLevelApproval::getMeasureApprovalId)
                .toList();
        if (approvalIdsForLevel.isEmpty()) {
            return new ApprovalHistoryQueryResult(List.of(), Map.of());
        }
        Map<Long, String> approvalIdToLevelCode = levelApprovalsForLevel.stream()
                .collect(Collectors.toMap(MeasureLevelApproval::getMeasureApprovalId,
                        MeasureLevelApproval::getToMeasureLevelCode, (a, b) -> a));
        // 3) measure_approval_history: 이력 전체 조회 (reg_dtm 오름차순)
        List<MeasureApprovalHistory> histories = measureApprovalHistoryJpaRepository
                .findByMeasureApprovalIdInOrderByRegDtmAsc(approvalIdsForLevel);
        // 4) 승인자 ID 목록 및 Map (id → approvalOrder만, 역할 해석은 서비스에서)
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
                .map(h -> toRowDto(h, approvalIdToLevelCode.get(h.getMeasureApprovalId())))
                .toList();
        return new ApprovalHistoryQueryResult(rows, approverMap);
    }

    private static ApprovalHistoryRowDto toRowDto(MeasureApprovalHistory h, String toLevelCode) {
        return ApprovalHistoryRowDto.builder()
                .approvalLogTypeCode(h.getApprovalLogTypeCode())
                .comment(h.getComment())
                .actorId(h.getRegId())
                .measureApprovalId(h.getMeasureApprovalId())
                .measureApproverId(h.getMeasureApproverId())
                .regDtm(h.getRegDtm())
                .toLevelCode(toLevelCode)
                .build();
    }

    @Override
    public List<MeasureApprovalHistory> findByIdIn(List<Long> ids) {
        return measureApprovalHistoryJpaRepository.findAllById(ids);
    }
}
