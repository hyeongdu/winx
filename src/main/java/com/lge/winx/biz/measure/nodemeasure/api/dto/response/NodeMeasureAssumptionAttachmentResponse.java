package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Measure assumption 첨부파일 응답")
public record NodeMeasureAssumptionAttachmentResponse(
        @Schema(description = "첨부 ID", example = "101") Long attachmentId,
        @Schema(description = "원본 파일명", example = "assumption.pdf") String fileName,
        @Schema(description = "다운로드 URL", example = "/v2/measure/node-measures/1/attachments/assumptions/101") String downloadUrl
) {
}
