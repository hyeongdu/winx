package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class NodeStaffingContextDto {
    private String nodeType;
    private Long nodeId;
    private String nodeName;
    private NodePathDto path;
    private NodeStaffingDto staffing;
    private NodeStaffingCandidatesDto candidates;
    private Boolean isAuthInheritanceDetached;

    public NodeStaffingContextDto(String nodeType, Long nodeId, String nodeName,
            NodePathDto path, NodeStaffingDto staffing, NodeStaffingCandidatesDto candidates,
            Boolean isAuthInheritanceDetached) {
        this.nodeType = nodeType;
        this.nodeId = nodeId;
        this.nodeName = nodeName;
        this.path = path;
        this.staffing = staffing;
        this.candidates = candidates;
        this.isAuthInheritanceDetached = isAuthInheritanceDetached;
    }
}
