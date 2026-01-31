package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure 정보 + 레벨별 승인 이력 응답 DTO.
 * measure_approval_history + measure_approval + measure_level_approval join 결과를
 * 레벨별로 그룹핑하여 제공.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure 정보 + 레벨별 승인 이력")
public class NodeMeasureWithApprovalHistoryResponse {

    @Schema(description = "Measure(node_measure) 정보")
    private NodeMeasureResponse measure;

    @Schema(description = "레벨별 승인 이력 (IDENTIFICATION, PLAN, IMPLEMENTATION, REALIZATION 등)")
    private List<LevelApprovalHistoryResponse> levelApprovalHistories;
}
