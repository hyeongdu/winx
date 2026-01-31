package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure(node_measure) 정보 응답 DTO.
 * 승인 요청 플로우: 승인 요청 → measure 등록(measure usecase) → 승인 요청 처리 후,
 * measure 등록 결과(또는 기존 measure)를 이 DTO 형태로 반환한다.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure(node_measure) 정보 응답")
public class NodeMeasureResponse {
    @Schema(description = "Measure ID")
    private Long nodeMeasureId;
}
