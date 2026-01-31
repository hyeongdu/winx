package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 레벨별 승인 이력 응답 DTO.
 * e.g. IDENTIFICATION { { (승인취소 cd,nm), 사용자정보(부서,직급,이름), comment, 날짜 }, ... }
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "레벨별 승인 이력 목록")
public class LevelApprovalHistoryResponse {

    @Schema(description = "Measure 레벨 코드 (e.g. 01 IDENTIFICATION)")
    private String measureLevelCode;

    @Schema(description = "Measure 레벨명 (e.g. IDENTIFICATION)")
    private String measureLevelName;

    @Schema(description = "해당 레벨의 승인 이력 목록")
    private List<ApprovalHistoryItemResponse> items;
}
