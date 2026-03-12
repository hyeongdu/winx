package com.lge.winx.biz.archiving.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Archive 생성 응답 DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Archive 생성 응답")
public class ArchivingCreateResponse {

    @Schema(description = "생성된 Archive ID", example = "4")
    private Long id;

    @Schema(description = "생성된 Archive 이름", example = "2024년 4월 마감 Archive")
    private String archiveName;

    public ArchivingCreateResponse(Long id, String archiveName) {
        this.id = id;
        this.archiveName = archiveName;
    }
}
