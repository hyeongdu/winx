package com.lge.winx.biz.biznodes.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@Schema(description = "노드 트리 항목")
public class NodeTreeNodeDto {
    @Schema(description = "노드 ID", example = "1")
    private Long id;

    @Schema(description = "노드 타입", example = "business")
    private String nodeType;

    @Schema(description = "노드명", example = "DX Transformation")
    private String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Measure 레벨 숫자(Measure 노드에서만 제공)", example = "1")
    private Integer measureLevel;

    @Schema(description = "하위 노드 목록")
    private List<NodeTreeNodeDto> children = new ArrayList<>();

    public static NodeTreeNodeDto of(Long id, String nodeType, String name) {
        NodeTreeNodeDto dto = new NodeTreeNodeDto();
        dto.setId(id);
        dto.setNodeType(nodeType);
        dto.setName(name);
        return dto;
    }

    public static NodeTreeNodeDto ofMeasure(Long id, String nodeType, String name, Integer measureLevel) {
        NodeTreeNodeDto dto = of(id, nodeType, name);
        dto.setMeasureLevel(measureLevel);
        return dto;
    }
}
