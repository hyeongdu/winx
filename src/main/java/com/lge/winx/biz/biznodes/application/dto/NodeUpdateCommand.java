package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;


@Getter
@Builder
@AllArgsConstructor
public class NodeUpdateCommand {


    private final Long id;
    private final NodeType type;
    private final Long businessId;
    private final String name;
}
