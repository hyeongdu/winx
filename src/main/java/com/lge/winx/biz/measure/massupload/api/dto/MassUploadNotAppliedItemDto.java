package com.lge.winx.biz.measure.massupload.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스펙 6.3 notApplied.items 한 건. 검증 실패 행의 시트·행·필드·에러코드·메시지·조치안내 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "미적용 1건 (sheet, row, field, errorCode, message, value, actionHint)")
public class MassUploadNotAppliedItemDto {

    @Schema(description = "시트명")
    private String sheet;

    @Schema(description = "행 번호 (1-based)")
    private Integer row;

    @Schema(description = "필드명")
    private String field;

    @Schema(description = "에러 코드")
    private String errorCode;

    @Schema(description = "에러 메시지")
    private String message;

    @Schema(description = "해당 셀 값")
    private String value;

    @Schema(description = "조치 안내")
    private String actionHint;

    @Schema(description = "Measure ID (기존 Measure 행인 경우)")
    private String trackingId;

    @Schema(description = "Mapping Code (신규 행인 경우)")
    private String mappingCode;
}
