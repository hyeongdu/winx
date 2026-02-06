package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "노드 정보")
public class NodeTreeNodeDto {
    @Schema(description = "노드 ID", example = "1")
    private Long id;
    @Schema(description = "노드 유형", example = "business")
    private String nodeType;
    @Schema(description = "노드명", example = "DX Transformation")
    private String name;
    @Schema(description = "하위 노드")
    private List<NodeTreeNodeDto> children = new ArrayList<>();

    public static NodeTreeNodeDto of(Long id, String nodeType, String name) {
        NodeTreeNodeDto dto = new NodeTreeNodeDto();
        dto.setId(id);
        dto.setNodeType(nodeType);
        dto.setName(name);
        return dto;
    }
}
