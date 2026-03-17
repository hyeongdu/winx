package com.lge.winx.biz.measure.coststructure.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Cost Structure 조회 검색 조건")
public class CostStructureSearchRequest {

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
    private DisplayType displayType;

    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";

    public enum DisplayType {
        PLAN, ACTFC, BOTH
    }
}
