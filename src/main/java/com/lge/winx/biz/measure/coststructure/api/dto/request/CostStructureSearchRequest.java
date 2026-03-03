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

    @Schema(description = "세별 코드 (보류 - 추후 정의)", example = "IL1")
    private String levelCode;

    @Schema(description = "계정 코드 (MeasurePotential.measureAccountCode 기준)", example = "AC001")
    private String accountCode;

    @Schema(description = "기간 구분 (MONTHLY: 월별, QUARTERLY: 분기별)", example = "MONTHLY")
    private PeriodType period;

    @Schema(description = "조회 년도", example = "2025")
    private Integer year;

    @Schema(description = "Display 타입 (PLAN / ACTFC / BOTH)", example = "PLAN")
    private DisplayType displayType;

    @Schema(description = "페이지 번호 (0부터 시작)", example = "0")
    private Integer page;

    @Schema(description = "페이지당 건수", example = "10")
    private Integer size;

    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";

    public enum DisplayType {
        PLAN, ACTFC, BOTH
    }

    public enum PeriodType {
        MONTHLY, QUARTERLY
    }
}
