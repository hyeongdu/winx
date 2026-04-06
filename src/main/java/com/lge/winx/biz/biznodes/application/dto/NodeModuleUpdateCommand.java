package com.lge.winx.biz.biznodes.application.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class NodeModuleUpdateCommand {

    private final Long id;
    private final Long businessId;
    private final String name;
    private final List<String> measureTypeCodes;
}
