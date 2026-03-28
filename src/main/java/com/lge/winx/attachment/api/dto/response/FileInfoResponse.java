package com.lge.winx.attachment.api.dto.response;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.persistence.entity.Attachment;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "파일 메타데이터 응답")
public class FileInfoResponse {

    @Schema(description = "첨부파일 ID")
    private Long id;

    @Schema(description = "원본 파일명")
    private String originalFilename;

    public static FileInfoResponse from(AttachmentMetadataDto dto) {
        return FileInfoResponse.builder()
                .id(dto.id())
                .originalFilename(dto.originalFilename())
                .build();
    }

    public static FileInfoResponse from(Attachment entity) {
        return FileInfoResponse.builder()
                .id(entity.getId())
                .originalFilename(entity.getName())
                .build();
    }
}
