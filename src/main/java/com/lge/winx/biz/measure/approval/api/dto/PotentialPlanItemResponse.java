package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 01→02 PLAN→IMPLEMENTATION(IL2) 승인 요청 시 Potential Plan 1건 (measure_potential_plan) + 상세 목록 — 프론트 노출용
 */
@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "Potential Plan 1건 + 상세 목록")
public class PotentialPlanItemResponse {

    @Schema(description = "Potential Plan ID (재승인 요청 시 기존 ID, 없으면 null)")
    private Long potentialPlanId;

    @Schema(description = "계정 코드", example = "AC001")
    private String accountCode;

    @Schema(description = "계정명", example = "계정명")
    private String accountName;

    @Schema(description = "정렬/추적용 ID")
    private Integer trackingId;

    @Schema(description = "연도별·월별 금액 상세 목록")
    private List<PotentialPlanDetailItemResponse> detailList;
}
