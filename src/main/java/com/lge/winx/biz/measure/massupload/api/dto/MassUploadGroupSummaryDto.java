package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 그룹 단위 응답 집계 (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md §3).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(description = "그룹 단위 집계 (그룹 개수 기준, 필드 고정 스키마)")
public class MassUploadGroupSummaryDto {

    @Schema(description = "이번 요청에서 식별된 전체 그룹 수")
    private int totalGroups;

    @Schema(description = "신규(Mapping 기준) 처리 시도 그룹 수")
    private int createAttempted;

    @Schema(description = "기존(Measure ID 기준) 처리 시도 그룹 수")
    private int modifyAttempted;

    @Schema(description = "신규 그룹 중 전부 성공한 수")
    private int createSucceeded;

    @Schema(description = "수정 그룹 중 전부 성공한 수")
    private int modifySucceeded;

    @Schema(description = "성공한 그룹 수 (create/modify 구분 없이)")
    private int succeededGroups;

    @Schema(description = "실패한 그룹 수")
    private int failedGroups;
}
