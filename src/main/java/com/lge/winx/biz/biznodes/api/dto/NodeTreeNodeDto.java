package com.lge.winx.biz.biznodes.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "노드 정보")
public class NodeTreeNodeDto {
    @Schema(description = "노드 ID", example = "1")
    private Long id;

    @Schema(description = "노드 유형", example = "business")
    private String nodeType;

    @Schema(description = "노드명", example = "DX Transformation")
    private String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Measure 레벨 숫자(Measure 노드에서만 제공)", example = "1")
    private Integer measureLevel;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Measure trackingId(Measure 노드에서만 제공)", example = "M-0001")
    private String trackingId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "보안 메저 여부(Measure 노드에서만 제공)", example = "false")
    private Boolean isSecure;

    @Schema(description = "해당 노드 하위에 연결된 Measure 개수", example = "3")
    private Integer measureCount;

    @Schema(description = "하위 노드")
    private List<NodeTreeNodeDto> children = new ArrayList<>();

    public static NodeTreeNodeDto of(Long id, String nodeType, String name) {
        NodeTreeNodeDto dto = new NodeTreeNodeDto();
        dto.setId(id);
        dto.setNodeType(nodeType);
        dto.setName(name);
        return dto;
    }

    public static NodeTreeNodeDto ofMeasure(
            Long id,
            String nodeType,
            String name,
            Integer measureLevel,
            String trackingId,
            boolean isSecure) {
        NodeTreeNodeDto dto = of(id, nodeType, name);
        dto.setMeasureLevel(measureLevel);
        dto.setTrackingId(trackingId);
        dto.setIsSecure(isSecure);
        dto.setMeasureCount(1);
        return dto;
    }
}
