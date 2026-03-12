package com.lge.winx.biz.archiving.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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

    @NotBlank(message = "businessId는 필수입니다.")
    @Schema(description = "Business ID", example = "BIZ-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String businessId;

    @NotBlank(message = "Archive 이름은 필수입니다.")
    @Schema(description = "Archive 이름", example = "2024년 4월 마감 Archive", requiredMode = Schema.RequiredMode.REQUIRED)
    private String archiveName;
}
