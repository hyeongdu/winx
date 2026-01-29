package com.lge.winx.biz.biztree.api.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodeTreeNodeDto {
    private Long id;
    private String nodeType;
    private String name;
    private List<NodeTreeNodeDto> children = new ArrayList<>();

    public static NodeTreeNodeDto of(Long id, String nodeType, String name) {
        NodeTreeNodeDto dto = new NodeTreeNodeDto();
        dto.setId(id);
        dto.setNodeType(nodeType);
        dto.setName(name);
        return dto;
    }
}
