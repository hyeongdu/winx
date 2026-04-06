package com.lge.winx.biz.archiving.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Archive 생성 요청 DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Archive 생성 요청")
public class CreateArchivingRequest {

    @NotBlank(message = "Archive 이름은 필수입니다.")
    @Schema(description = "Archive 이름", example = "2024년 4월 마감 Archive", requiredMode = Schema.RequiredMode.REQUIRED)
    private String archiveName;

    @NotNull(message = "노드 비즈니스 ID는 필수입니다.")
    @Schema(description = "노드 비즈니스 ID", example = "1")
    private Long nodeBusinessId;

    @Schema(description = "캡처 연도", example = "2026")
    private Integer captureForecastYear;

    @Schema(description = "캡처 월", example = "4")
    private Integer captureForecastMonth;

    @Schema(description = "캡처 여부 (0: 미캡처, 1: 캡처)", example = "1")
    private Boolean isCaptured;
}
