package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class NodeDeleteCommand {
    private final NodeType type;
    private final Long id;
    private final Long businessId;
}
