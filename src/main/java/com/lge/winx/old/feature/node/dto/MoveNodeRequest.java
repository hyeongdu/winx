package com.lge.winx.old.feature.node.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MoveNodeRequest {
    private Long nodeId; // 이동할 노드 ID
    private String nodeType; // 이동할 노드 타입
    private Long newParentId; // 새로운 부모 노드 ID
    private String newParentType; // 새로운 부모 노드 타입
}
