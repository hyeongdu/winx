package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * {@code count} + {@code groups[]} (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md §2).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(description = "그룹 목록 섹션 (count + groups, 필드 고정 스키마)")
public class MassUploadGroupSectionDto {

    @Schema(description = "그룹 개수")
    private int count;

    @Schema(description = "그룹 목록")
    private List<MassUploadGroupItemDto> groups;
}
