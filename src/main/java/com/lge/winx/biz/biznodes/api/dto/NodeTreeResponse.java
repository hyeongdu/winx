package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "노드 트리 응답")
public class NodeTreeResponse {
    @Schema(description = "루트 노드")
    private NodeTreeNodeDto root;
}
