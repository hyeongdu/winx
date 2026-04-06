package com.lge.winx.biz.biznodes.application.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class NodeCreateModuleCommand {

    private final String name;
    private final Long businessId;
    private final Long pmoId;
    private final Long moduleLeaderId;
    private final Long moduleControllerId;
    private final Long boardCoachId;
    private final List<String> measureTypeCodes;
}
