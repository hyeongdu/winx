package com.lge.winx.biz.lookup.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Lookup 코드 계층 노드 (Measure Account 등 parent_code 구조)")
public class LookupCodeTreeNodeResponse {

    @Schema(description = "코드")
    private String code;

    @Schema(description = "명칭 (lang 파라미터에 따라 한글 또는 영문)")
    private String name;

    @Schema(description = "계층 레벨 (1: 최상위, 2: 하위)")
    private Integer level;

    @Schema(description = "상위 코드 (최상위인 경우 null)")
    private String parentCode;

    @Schema(description = "정렬 순서")
    private Integer sortOrder;

    @Schema(description = "하위 노드 목록")
    @Builder.Default
    private List<LookupCodeTreeNodeResponse> children = new ArrayList<>();
}
