package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NodeDeleteHistoryItemResponse {

    @Schema(description = "삭제 히스토리 ID", example = "100")
    private Long historyId;

    @Schema(description = "노드 타입", example = "module")
    private String nodeType;

    @Schema(description = "노드 ID", example = "10")
    private Long nodeId;

    @Schema(description = "노드 이름", example = "경영관리")
    private String nodeName;

    @Schema(description = "현재 경로", example = "사업A > 경영관리")
    private String path;

    @Schema(description = "삭제일시", example = "2025-01-15T14:30:00")
    private LocalDateTime deletedAt;

    @Schema(description = "삭제자", example = "홍길동")
    private String deletedBy;

    public static NodeDeleteHistoryItemResponse from(
            com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryItemDto item) {
        return new NodeDeleteHistoryItemResponse(
                item.getHistoryId(),
                item.getNodeType(),
                item.getNodeId(),
                item.getNodeName(),
                item.getPath(),
                item.getDeletedAt(),
                item.getDeletedBy());
    }
}
