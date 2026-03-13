package com.lge.winx.attachment.application.dto;

public record AttachmentMetadataDto(
        Long id,
        String attachTypeCode,
        Long refId,
        String originalFilename,
        String filePath
) {
}
