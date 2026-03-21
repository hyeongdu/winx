package com.lge.winx.biz.measure.coststructure.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Cost Structure 계정별 Measure 목록 조회 검색 조건")
public class CostStructureAccountRequest {

    @NotBlank(message = "accountCode는 필수입니다.")
    @Schema(description = "계정 코드 (필수)", example = "ACC-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String accountCode;

    @NotNull(message = "businessId는 필수입니다.")
    @Schema(description = "사업 ID (필수)", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @NotNull(message = "year는 필수입니다.")
    @Schema(description = "조회 년도 (필수)", example = "2025", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer year;

    @Schema(description = "모듈 ID", example = "1")
    private Long moduleId;

    @Schema(description = "워크스트림 ID", example = "1")
    private Long workstreamId;

    @Schema(description = "프로젝트 ID", example = "1")
    private Long projectId;

    @Schema(description = "이니셔티브 ID", example = "1")
    private Long initiativeId;

    @Schema(description = "Display 타입 (PLAN / ACTFC / BOTH)", example = "PLAN")
    private CostStructureSearchRequest.DisplayType displayType;

    @Schema(description = "페이지 번호 (0-based)", example = "0", defaultValue = "0")
    private int page = 0;

    @Schema(description = "페이지 크기", example = "10", defaultValue = "10")
    private int size = 10;

    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";
}
