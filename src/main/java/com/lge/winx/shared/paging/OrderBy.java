package com.lge.winx.shared.paging;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderBy {
    @Schema(description = "정렬 대상 필드명", example = "upd_dtm")
    private String property;

    @Schema(description = "정렬 방향 (asc/desc)", example = "desc")
    private String direction;
}
