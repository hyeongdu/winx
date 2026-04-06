package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure 소유자 이관 대상 목록 조회 요청")
@ToString
public class MeasureOwnerTransferListRequest {

    @NotNull(message = "nodeBusinessId는 필수값입니다.")
    @Schema(description = "사업(비즈니스) ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @Schema(description = "검색어 (Tracking ID / Measure Name / Owner Name 중 하나라도 포함되면 반환, nullable)")
    private String keyword;

    @Schema(description = "Module ID (nullable)")
    private Long moduleId;

    @Schema(description = "Workstream ID (nullable)")
    private Long workstreamId;

    @Schema(description = "Project ID (nullable)")
    private Long projectId;

    @Schema(description = "Initiative ID (nullable)")
    private Long initiativeId;

    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";

    @Schema(description = "Page number (0-based)", example = "0")
    private Integer page = 0;

    @Schema(description = "Page size", example = "20")
    private Integer size = 20;

    @Schema(description = "Sort (허용 필드: regDtm, updDtm, trackingId, name, measureLevelCode)", example = "regDtm,desc")
    private String sort = "regDtm,desc";
}
