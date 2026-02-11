package com.lge.winx.biz.biznodes.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NodeDeleteHistoryHeadDto {
    private final Long historyId;
    private final String tableCode;
    private final Long nodeId;
    private final LocalDateTime deletedAt;
    private final String deletedBy;
}
