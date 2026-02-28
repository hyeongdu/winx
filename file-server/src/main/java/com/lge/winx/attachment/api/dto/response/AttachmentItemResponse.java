package com.lge.winx.attachment.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Attachment item response")
public class AttachmentItemResponse {

    @Schema(description = "Attachment ID", example = "1")
    private Long id;

    @Schema(description = "Attachment type code", example = "NOTICE")
    private String attachTypeCode;

    @Schema(description = "Reference table ID", example = "1001")
    private Long refId;

    @Schema(description = "Original file name", example = "guide.pdf")
    private String name;

    @Schema(description = "File path (relative, UUID for uniqueness)", example = "NOTICE/2026/02/uuid.pdf")
    private String filePath;
}
