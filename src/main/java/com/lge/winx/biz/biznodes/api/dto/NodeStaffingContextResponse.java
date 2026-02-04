package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "노드 담당자 컨텍스트")
public class NodeStaffingContextResponse {
    @Schema(description = "노드 타입")
    private String nodeType;
    @Schema(description = "노드 ID")
    private Long nodeId;
    @Schema(description = "노드명")
    private String nodeName;
    @Schema(description = "노드 경로")
    private NodePathResponse path;
    @Schema(description = "현재 담당자")
    private NodeStaffingResponse staffing;
    @Schema(description = "담당자 후보")
    private NodeStaffingCandidatesResponse candidates;

    public NodeStaffingContextResponse(String nodeType, Long nodeId, String nodeName,
            NodePathResponse path, NodeStaffingResponse staffing, NodeStaffingCandidatesResponse candidates) {
        this.nodeType = nodeType;
        this.nodeId = nodeId;
        this.nodeName = nodeName;
        this.path = path;
        this.staffing = staffing;
        this.candidates = candidates;
    }
}
