package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class NodeMoveCommand {
    private final Long businessId;
    private final NodeType nodeType;
    private final Long nodeId;
    private final NodeType toParentType;
    private final Long toParentId;
}
