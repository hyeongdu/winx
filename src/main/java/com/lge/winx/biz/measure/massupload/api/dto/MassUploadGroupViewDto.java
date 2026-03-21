package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 행 단위 응답과 병행하는 그룹 단위 뷰 (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md §2).
 * <p>{@link MassUploadResponseDto#getGroupView()}에 매핑.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "그룹 단위 응답 (group-v1)")
public class MassUploadGroupViewDto {

    public static final String SCHEMA_GROUP_V1 = "group-v1";

    @Schema(description = "스키마 버전", example = "group-v1")
    private String schemaVersion;

    @Schema(description = "그룹 집계")
    private MassUploadGroupSummaryDto summary;

    @Schema(description = "성공 그룹")
    private MassUploadGroupSectionDto applied;

    @Schema(description = "실패 그룹")
    private MassUploadGroupSectionDto notApplied;
}
