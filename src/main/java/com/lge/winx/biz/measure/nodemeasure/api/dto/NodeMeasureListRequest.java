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
@Schema(description = "NodeMeasure list request")
@ToString
public class NodeMeasureListRequest {


    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";

    @Schema(description = "Page number (0-based)", example = "0")
    private Integer page = 0;

    @Schema(description = "Page size", example = "20")
    private Integer size = 20;

    @Schema(description = "Sort (허용 필드: regDtm, name, trackingId, measureLevelCode, measureStatusCode)", example = "regDtm,desc")
    private String sort = "regDtm,desc";

    @NotNull(message = "businessId는 필수값입니다.")
    @Schema(description = "Business ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @Schema(description = "Module ID", example = "101")
    private Long moduleId;

    @Schema(description = "Workstream ID", example = "201")
    private Long workstreamId;

    @Schema(description = "Project ID", example = "301")
    private Long projectId;

    @Schema(description = "Initiative ID", example = "401")
    private Long initiativeId;

    @Schema(description = "Owner ID", example = "10001")
    private Long ownerId;

    @Schema(description = "조회 연도", example = "2025")
    private Integer year;

    @Schema(description = "Measure 상태 코드 (00: Started, 01: Completed, 02: Dropped, 04: Not Started)", example = "00")
    private String status;

    @Schema(description = "Measure 레벨 코드 (00: IL0, 01: IL1, 02: IL2, 03: IL3, 04: IL4)", example = "02")
    private String level;

    @Schema(description = "검색어 (MeasureID, MeasureName, Owner 이름 또는 Department 이름에 포함된 경우)", example = "WINX")
    private String keyword;
}
