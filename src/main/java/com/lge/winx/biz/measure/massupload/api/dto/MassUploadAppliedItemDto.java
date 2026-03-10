package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스펙 6.2 applied.items 한 건. Measure는 sheet·row·mappingCode·trackingId, Task/Potential은 시트·행·식별자 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "적용된 1건 (Measure: sheet, row, mappingCode, trackingId / Task·Potential: 시트·행·식별자)")
public class MassUploadAppliedItemDto {

    @Schema(description = "시트명")
    private String sheet;

    @Schema(description = "행 번호 (1-based)")
    private Integer row;

    @Schema(description = "Mapping Code (없으면 null)")
    private String mappingCode;

    @Schema(description = "Measure ID (tracking_id) 또는 Task/Potential 식별자")
    private String trackingId;
}
