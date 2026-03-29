package com.lge.winx.biz.biznodes.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import java.util.List;


@Getter
@Builder
@AllArgsConstructor
public class NodeRestoreCommand {

    private final Long businessId;
    private final List<Long> historyIds;
}
