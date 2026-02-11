package com.lge.winx.biz.biznodes.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NodeDeleteHistoryItemDto {
    private final Long historyId;
    private final String nodeType;
    private final Long nodeId;
    private final String nodeName;
    private final String path;
    private final LocalDateTime deletedAt;
    private final String deletedBy;
}
