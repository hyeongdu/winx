package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Collections;

/**
 * 행 단위 응답과 병행하는 그룹 단위 뷰 (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md §2).
 * <p>{@link MassUploadResponseDto#getGroupView()}에 매핑.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(description = "그룹 단위 응답 (group-v1, 필드 고정 스키마)")
public class MassUploadGroupViewDto {

    public static final String SCHEMA_GROUP_V1 = "group-v1";

    /**
     * 그룹 데이터가 없을 때(파싱 오류·맵 없음 등)에도 응답 스키마를 동일하게 맞추기 위한 빈 뷰.
     */
    public static MassUploadGroupViewDto empty() {
        return MassUploadGroupViewDto.builder()
                .schemaVersion(SCHEMA_GROUP_V1)
                .summary(MassUploadGroupSummaryDto.builder()
                        .totalGroups(0)
                        .createAttempted(0)
                        .modifyAttempted(0)
                        .createSucceeded(0)
                        .modifySucceeded(0)
                        .succeededGroups(0)
                        .failedGroups(0)
                        .build())
                .applied(MassUploadGroupSectionDto.builder()
                        .count(0)
                        .groups(Collections.emptyList())
                        .build())
                .notApplied(MassUploadGroupSectionDto.builder()
                        .count(0)
                        .groups(Collections.emptyList())
                        .build())
                .build();
    }

    @Schema(description = "스키마 버전", example = "group-v1")
    private String schemaVersion;

    @Schema(description = "그룹 집계")
    private MassUploadGroupSummaryDto summary;

    @Schema(description = "성공 그룹")
    private MassUploadGroupSectionDto applied;

    @Schema(description = "실패 그룹")
    private MassUploadGroupSectionDto notApplied;
}
