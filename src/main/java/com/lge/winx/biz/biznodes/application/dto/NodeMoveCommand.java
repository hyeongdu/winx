package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
public class NodeMoveCommand {
    private final Long businessId;
    private final NodeType nodeType;
    private final Long nodeId;
    private final NodeType toParentType;
    private final Long toParentId;
}
