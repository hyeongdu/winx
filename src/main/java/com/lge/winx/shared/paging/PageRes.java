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
@Schema(description = "페이징 응답 데이터")
public class PageRes<T> {
    @Schema(description = "데이터 목록")
    private T content;
    @Schema(description = "페이징 메타 정보")
    private PageInfo pageInfo;
}
