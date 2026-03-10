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

    /** 검증 실패로 DB 미반영 건 목록 (에러 코드·메시지·조치 안내 포함) */
    @Schema(description = "미적용 건 (검증 실패)")
    private MassUploadNotAppliedDto notApplied;
}
