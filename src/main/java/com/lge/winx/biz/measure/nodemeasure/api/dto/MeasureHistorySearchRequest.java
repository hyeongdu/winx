package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure History 검색 요청")
@ToString
public class MeasureHistorySearchRequest {
    @Schema(description = "페이지 번호 (0-based)", example = "0")
    private Integer page = 0;

    @Schema(description = "페이지 크기", example = "20")
    private Integer size = 20;

    @Schema(description = "정렬 필드", example = "regDtm,desc")
    private String sort = "regDtm,desc";

    @Schema(description = "시작일", example = "2025-01-01")
    private LocalDate startDate;

    @Schema(description = "종료일", example = "2025-12-31")
    private LocalDate endDate;

    @Schema(description = "단계 코드 (IL1, IL2, IL3 등)", example = "IL3")
    private String measureLevelCode;

    @Schema(description = "유형1 코드 (Measure, Task, Potential 등)", example = "MEASURE")
    private String measureLogTargetCode;

    @Schema(description = "유형2 코드 (등록, 수정, 상태변경 등)", example = "UPDATE_STATUS")
    private String measureLogTypeCode;

    @Schema(description = "검색어 (사용자 노번/이름 또는 코멘트 내용)", example = "홍길동")
    private String keyword;
}
