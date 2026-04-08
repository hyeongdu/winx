package com.lge.winx.biz.archiving.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Archive 목록 조회 응답 DTO (한 행).
 */
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Archive 목록 한 행 응답")
public class ArchivingListResponse {

    @Schema(description = "Archive ID", example = "1")
    private Long id;

    @Schema(description = "Archive 이름", example = "2024년 1월 마감 Archive")
    private String archiveName;

    @Schema(description = "생성일시", example = "2024-02-01T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "생성자", example = "홍길동")
    private String createdBy;

    @Schema(description = "캡처 연도", example = "2026")
    private String captureForecastYear;

    @Schema(description = "캡처 월", example = "04")
    private String captureForecastMonth;

    @Schema(description = "캡처 여부", example = "true")
    private Boolean isCaptured;

    @Schema(description = "생성자 직급", example = "Senior Manager")
    private String creatorPosition;

    public ArchivingListResponse(Long id, String archiveName, LocalDateTime createdAt, String createdBy) {
        this.id = id;
        this.archiveName = archiveName;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public ArchivingListResponse(Long id, String archiveName, LocalDateTime createdAt, String createdBy,
            String captureForecastYear, String captureForecastMonth, Boolean isCaptured) {
        this.id = id;
        this.archiveName = archiveName;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.captureForecastYear = captureForecastYear;
        this.captureForecastMonth = captureForecastMonth;
        this.isCaptured = isCaptured;
    }
}
