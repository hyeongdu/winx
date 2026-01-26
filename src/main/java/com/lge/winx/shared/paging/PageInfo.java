package com.lge.winx.shared.paging;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageInfo {
    @Schema(description = "현재 페이지 (0부터 시작)", example = "0")
    private int page;

    @Schema(description = "페이지당 데이터 수", example = "15")
    private int size;

    @Schema(description = "전체 페이지 수", example = "24")
    private int totalPages;

    @Schema(description = "전체 데이터 개수", example = "354")
    private long totalElements;

    @Schema(description = "첫 페이지 여부", example = "true")
    private boolean isFirst;

    @Schema(description = "마지막 페이지 여부", example = "false")
    private boolean isLast;

    @Schema(description = "정렬 정보")
    private List<OrderBy> sort;
}
