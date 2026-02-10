package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import java.util.List;

@Getter
@RequiredArgsConstructor
public class NodeRestoreCommand {
    private final Long businessId;
    private final List<Long> historyIds;
}
