package com.lge.winx.content.notice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "공지사항 첨부파일 응답")
public record NoticeAttachmentResponse(
        @Schema(description = "첨부 ID", example = "101") Long attachmentId,
        @Schema(description = "원본 파일명", example = "notice.pdf") String fileName,
        @Schema(description = "다운로드 URL", example = "/v2/notices/1/attachments/101") String downloadUrl
) {
}
