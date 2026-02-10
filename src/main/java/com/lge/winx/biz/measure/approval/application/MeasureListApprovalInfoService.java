package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.dto.MeasureListApprovalInfoDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureListApprovalInfoUseCase;
import com.lge.winx.biz.measure.approval.persistence.dto.MeasureLevelDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureListApprovalInfoQueryPort;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 목록에 대한 레벨상향·DROP 승인일 조회 Service.
 * <p>
 * 입력 Measure DTO 목록에서 (measureId, measureLevelCode) 조합을 추출·중복 제거한 뒤 Port에 넘기고,
 * level_up / drop 승인일이 조립된 결과를 반환한다.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureListApprovalInfoService implements MeasureListApprovalInfoUseCase {

    private final MeasureListApprovalInfoQueryPort measureListApprovalInfoQueryPort;

    @Override
    public List<MeasureListApprovalInfoDto> getApprovalInfo(List<NodeMeasureListItemDto> measures) {
        if (measures == null || measures.isEmpty()) {
            return List.of();
        }
        // Application 단: measures에서 조회 조건(measureId, measureLevelCode) 추출·중복 제거
        List<MeasureLevelDto> conditions = buildConditions(measures);
        return measureListApprovalInfoQueryPort.getApprovalInfo(conditions, measures);
    }

    /**
     * measures에서 (measureId, measureLevelCode) 조합을 추출. id·levelCode가 모두 있는 경우만, 중복 제거 후 순서 유지.
     */
    private static List<MeasureLevelDto> buildConditions(List<NodeMeasureListItemDto> measures) {
        Set<ConditionKey> seen = new LinkedHashSet<>();
        List<MeasureLevelDto> conditions = new ArrayList<>();
        for (NodeMeasureListItemDto m : measures) {
            if (m.getId() == null || m.getMeasureLevelCode() == null || m.getMeasureLevelCode().isBlank()) {
                continue;
            }
            ConditionKey key = new ConditionKey(m.getId(), m.getMeasureLevelCode());
            if (seen.add(key)) {
                conditions.add(new MeasureLevelDto(m.getId(), m.getMeasureLevelCode()));
            }
        }
        return conditions;
    }

    private record ConditionKey(Long measureId, String measureLevelCode) {}
}
