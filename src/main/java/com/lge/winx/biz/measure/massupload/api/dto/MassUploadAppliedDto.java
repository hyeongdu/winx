package com.lge.winx.biz.measure.massupload.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** 스펙 6.2 applied. 검증 통과 후 DB에 반영된 건 수와 상세 목록 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "적용된 건 목록")
public class MassUploadAppliedDto {

    @Schema(description = "적용 건수")
    private int count;

    @Schema(description = "적용 건 상세 (시트·행·mappingCode·trackingId 등)")
    private List<MassUploadAppliedItemDto> items;
}
