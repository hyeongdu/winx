package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;


@Getter
@Builder
@AllArgsConstructor
public class NodeCreateCommand {


    private final NodeType type;
    private final String name;
    private final NodeType parentType;
    private final Long parentId;
    private final Long businessId;
    private final Long pmoId;
    private final Long moduleLeaderId;
    private final Long moduleControllerId;
    private final Long boardCoachId;
    private final Boolean isAuthInheritanceDetached;
    private final Long measureOwnerId;
}
