package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.MeasureListApprovalInfoDto;
import com.lge.winx.biz.measure.approval.persistence.dto.DropApprovalRowDto;
import com.lge.winx.biz.measure.approval.persistence.dto.LevelUpApprovalRowDto;
import com.lge.winx.biz.measure.approval.persistence.dto.MeasureLevelDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureListApprovalInfoQueryPort;
import com.lge.winx.biz.measure.approval.persistence.repository.MeasureListApprovalInfoQueryRepository;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Measure 목록에 대한 레벨상향·DROP 승인일 일괄 조회 Adapter.
 * <p>
 * Repository에서 (measureId, measureLevelCode) 단위로 레벨상향 승인일·DROP 승인일을 조회한 뒤,
 * 입력 Measure 목록 순서를 유지하며 {@link MeasureListApprovalInfoDto} 목록으로 조립해 반환한다.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureListApprovalInfoQueryAdapter implements MeasureListApprovalInfoQueryPort {

    private final MeasureListApprovalInfoQueryRepository measureListApprovalInfoQueryRepository;

    /**
     * 조회 조건(conditions)으로 레벨상향·DROP 승인일을 조회한 뒤, measures 순서대로 결과 DTO 목록을 조립해 반환.
     * <p>
     * 조건 추출·중복 제거는 Application(Service)에서 수행하고, Adapter는 조회·매핑·조립만 담당.
     * </p>
     *
     * @param conditions Application에서 추출한 (measureId, measureLevelCode) 조회 조건 목록
     * @param measures   결과 순서의 기준이 되는 Measure 목록
     * @return measureId, measureLevelCode, levelApprovalDtm, dropApprovalDtm 목록 (measures 순서)
     */
    @Override
    public List<MeasureListApprovalInfoDto> getApprovalInfo(
            List<MeasureLevelDto> conditions, List<NodeMeasureListItemDto> measures) {
        if (measures == null || measures.isEmpty()) {
            return List.of();
        }

        // 조회할 조건이 없으면 승인일 없이 DTO만 measures 순서대로 반환
        if (conditions == null || conditions.isEmpty()) {
            return measures.stream().map(m -> MeasureListApprovalInfoDto.builder()
                    .measureId(m.getId())
                    .measureLevelCode(m.getMeasureLevelCode())
                    .levelApprovalDtm(null)
                    .dropApprovalDtm(null)
                    .build()).toList();
        }

        // (measureId, measureLevelCode) 조건으로 레벨상향·DROP 승인일 조회 (각 1회 쿼리)
        List<LevelUpApprovalRowDto> levelUpRows = measureListApprovalInfoQueryRepository
                .findLevelUpApprovalByMeasureIdAndToMeasureLevelCode(conditions);
        List<DropApprovalRowDto> dropRows = measureListApprovalInfoQueryRepository
                .findDropApprovalByMeasureIdAndMeasureLevelCode(conditions);

        // (measureId, measureLevelCode) → 승인일 매핑 (동일 키 여러 건이면 최신일만 유지)
        Map<Key, LocalDateTime> levelUpMap = new HashMap<>();
        for (LevelUpApprovalRowDto row : levelUpRows) {
            Key k = new Key(row.getMeasureId(), row.getMeasureLevelCode());
            LocalDateTime existing = levelUpMap.get(k);
            if (existing == null || (row.getApprovedDate() != null && row.getApprovedDate().isAfter(existing))) {
                levelUpMap.put(k, row.getApprovedDate());
            }
        }
        Map<Key, LocalDateTime> dropMap = new HashMap<>();
        for (DropApprovalRowDto row : dropRows) {
            Key k = new Key(row.getMeasureId(), row.getMeasureLevelCode());
            LocalDateTime existing = dropMap.get(k);
            if (existing == null || (row.getApprovedDate() != null && row.getApprovedDate().isAfter(existing))) {
                dropMap.put(k, row.getApprovedDate());
            }
        }

        // 입력 순서대로 DTO 생성 (조회 결과 없으면 null)
        return measures.stream()
                .map(m -> {
                    Key k = new Key(m.getId(), m.getMeasureLevelCode());
                    return MeasureListApprovalInfoDto.builder()
                            .measureId(m.getId())
                            .measureLevelCode(m.getMeasureLevelCode())
                            .levelApprovalDtm(levelUpMap.get(k))
                            .dropApprovalDtm(dropMap.get(k))
                            .build();
                })
                .toList();
    }

    /** (measureId, measureLevelCode) 복합 키. Map 조회용. */
    private record Key(Long measureId, String measureLevelCode) {}
}
