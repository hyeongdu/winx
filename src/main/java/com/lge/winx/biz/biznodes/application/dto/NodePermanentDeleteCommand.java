package com.lge.winx.biz.biznodes.application.dto;

import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class NodePermanentDeleteCommand {

    private final Long businessId;
    private final List<Long> historyIds;
}
