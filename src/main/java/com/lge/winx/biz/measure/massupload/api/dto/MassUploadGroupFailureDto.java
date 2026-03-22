package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 그룹 실패 상세 1건 (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md §5).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(description = "그룹 내 실패 행 1건 (필드 고정 스키마, 미사용 값은 null)")
public class MassUploadGroupFailureDto {

    @Schema(description = "시트명")
    private String sheet;

    @Schema(description = "데이터 행 번호")
    private Integer row;

    @Schema(description = "에러 코드")
    private String errorCode;

    @Schema(description = "메시지")
    private String message;

    @Schema(description = "문제 필드")
    private String field;
}
