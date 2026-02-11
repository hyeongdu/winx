package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NodeDeleteHistorySearchRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

    @Schema(description = "노드 이름 키워드 (부분일치)", example = "경영")
    private String keyword;

    @Schema(description = "삭제일 시작(포함)", example = "2025-01-01")
    private LocalDate startDate;

    @Schema(description = "삭제일 종료(포함)", example = "2025-12-31")
    private LocalDate endDate;

    @Schema(description = "페이지 번호 (0부터 시작)", example = "0")
    private Integer page;

    @Schema(description = "페이지 크기", example = "10")
    private Integer size;
}
