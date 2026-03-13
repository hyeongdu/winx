package com.lge.winx.attachment.application.dto;

public record AttachmentSaveCommand(
        String attachTypeCode,
        Long refId,
        String regId
) {
}
