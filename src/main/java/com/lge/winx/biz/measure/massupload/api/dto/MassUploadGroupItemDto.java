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
 * applied / notApplied 그룹 배열의 한 요소 (MASS_UPLOAD_GROUP_RESPONSE_SPEC.md §4).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(description = "Measure 그룹 1건 (필드 고정 스키마, 미사용 값은 null)")
public class MassUploadGroupItemDto {

    @Schema(description = "node_measure.tracking_id (문자열 식별자). 없으면 null")
    private String trackingId;

    @Schema(description = "node_measure.id (DB PK). 다른 API의 measureId(Long)와 동일. 없으면 null")
    private Long nodeMeasureId;

    @Schema(description = "Mapping Code (신규·식별용). 없으면 null")
    private String mappingCode;

    @Schema(description = "표시명. 없으면 null")
    private String measureName;

    @Schema(description = "CREATE | MODIFY")
    private String kind;

    @Schema(description = "요약 메시지")
    private String message;

    @Schema(description = "실패 상세 (notApplied 그룹에서만)")
    private List<MassUploadGroupFailureDto> failures;
}
