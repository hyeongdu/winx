package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mass Upload API 응답 data (스펙 6.1).
 * <p>mass_upload.response 컬럼에 이 구조를 JSON으로 저장하고, API 응답 body의 data로 동일 객체를 반환.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Mass Upload 응답 (summary, applied, notApplied)")
public class MassUploadResponseDto {

    /** 전체 행 수·적용 건 수·미적용 건 수 요약 */
    @Schema(description = "요약")
    private MassUploadSummaryDto summary;

    /** 검증 통과 후 DB 반영된 건 목록 */
    @Schema(description = "적용된 건")
    private MassUploadAppliedDto applied;

    /**
     * 미적용 건수 요약. {@code groupView}가 있으면 상세는 그룹 뷰에만 있고 {@code items}는 비어 있다.
     */
    @Schema(description = "미적용 건 (검증 실패). groupView가 있으면 count만 채우고 items는 비움")
    private MassUploadNotAppliedDto notApplied;

    /**
     * 그룹 단위 뷰 (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md). 항상 포함하며, 그룹이 없으면 {@link MassUploadGroupViewDto#empty()}와 동일한 빈 구조.
     * 검증·적용 경로에서 실제 그룹이 있을 때는 미적용 상세의 단일 소스(행 단위 notApplied.items 비움).
     */
    @Schema(description = "그룹 단위 응답 (group-v1). 항상 존재; 그룹 없으면 applied/notApplied.groups 빈 배열")
    private MassUploadGroupViewDto groupView;
}
