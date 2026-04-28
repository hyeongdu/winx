package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class NodeStaffingUpdateCommand {

    private final Long nodeId;
    private final NodeType type;
    private final Long businessId;
    private final Boolean isAuthInheritanceDetached;
    private final Long pmoId;
    private final Long moduleLeaderId;
    private final Long moduleControllerId;
    private final Long boardCoachId;
}
